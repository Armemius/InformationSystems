package com.armemius.labwork.service.imports;

import com.armemius.labwork.data.domain.AppUser;
import com.moandjiezana.toml.Toml;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class TwoPhaseImportCoordinatorTest {

    private TwoPhaseImportCoordinator coordinator;
    private Validator validator;

    @BeforeEach
    void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
        coordinator = new TwoPhaseImportCoordinator(validator);
    }

    @Test
    void failsWhenStoragePrepareFails() {
        MockMultipartFile file = tomlFile(singleItemToml("x"));
        AtomicBoolean rollback = new AtomicBoolean(false);
        AtomicBoolean commit = new AtomicBoolean(false);

        TwoPhaseImportCoordinator.TwoPhaseHooks hooks = TwoPhaseImportCoordinator.TwoPhaseHooks.of(
                () -> {
                    throw new RuntimeException("storage down");
                },
                () -> commit.set(true),
                () -> rollback.set(true),
                () -> "permanent-key"
        );

        var result = coordinator.process(file, null, new SimpleWorkflow(), hooks);

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getFileS3Key()).isNull();
        assertThat(commit).isFalse();
        assertThat(rollback).isTrue();
    }

    @Test
    void rollsBackWhenPersistFailsAfterStaging() {
        MockMultipartFile file = tomlFile(singleItemToml("x"));
        AtomicBoolean prepared = new AtomicBoolean(false);
        AtomicBoolean commit = new AtomicBoolean(false);
        AtomicBoolean rollback = new AtomicBoolean(false);

        TwoPhaseImportCoordinator.TwoPhaseHooks hooks = TwoPhaseImportCoordinator.TwoPhaseHooks.of(
                () -> prepared.set(true),
                () -> commit.set(true),
                () -> rollback.set(true),
                () -> "permanent-key"
        );

        var result = coordinator.process(file, null, new FailingPersistWorkflow(), hooks);

        assertThat(prepared).isTrue();
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getFileS3Key()).isNull();
        assertThat(commit).isFalse();
        assertThat(rollback).isTrue();
    }

    @Test
    void rollsBackOnRuntimeBetweenItems() {
        MockMultipartFile file = tomlFile(twoItemToml("ok", "boom"));
        AtomicInteger persisted = new AtomicInteger(0);
        AtomicBoolean rollback = new AtomicBoolean(false);
        AtomicBoolean commit = new AtomicBoolean(false);

        TwoPhaseImportCoordinator.TwoPhaseHooks hooks = TwoPhaseImportCoordinator.TwoPhaseHooks.of(
                () -> {},
                () -> commit.set(true),
                () -> rollback.set(true),
                () -> "permanent-key"
        );

        var result = coordinator.process(
                file,
                null,
                new PartiallyFailingWorkflow(persisted),
                hooks
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getSuccessCount()).isEqualTo(1); // one item persisted before failure
        assertThat(persisted.get()).isEqualTo(1);
        assertThat(commit).isFalse();
        assertThat(rollback).isTrue();
        assertThat(result.getFileS3Key()).isNull();
    }

    private MockMultipartFile tomlFile(String content) {
        return new MockMultipartFile(
                "file",
                "file.toml",
                "application/toml",
                content.getBytes(StandardCharsets.UTF_8)
        );
    }

    private String singleItemToml(String name) {
        return "[[items]]\nname=\"" + name + "\"\n";
    }

    private String twoItemToml(String first, String second) {
        return "[[items]]\nname=\"" + first + "\"\n[[items]]\nname=\"" + second + "\"\n";
    }

    private record SimpleDto(String name) {}

    private static class SimpleWorkflow implements ImportWorkflow<SimpleDto> {
        @Override
        public String sectionName() {
            return "items";
        }

        @Override
        public String itemName() {
            return "Item";
        }

        @Override
        public SimpleDto parse(Map<String, Object> data) {
            return new SimpleDto((String) data.get("name"));
        }

        @Override
        public String validate(SimpleDto dto, int index) {
            return null;
        }

        @Override
        public void persist(SimpleDto dto, AppUser owner) {
            // no-op
        }
    }

    private class FailingPersistWorkflow extends SimpleWorkflow {
        @Override
        public void persist(SimpleDto dto, AppUser owner) {
            throw new RuntimeException("db down");
        }
    }

    private class PartiallyFailingWorkflow extends SimpleWorkflow {
        private final AtomicInteger persistedCounter;

        PartiallyFailingWorkflow(AtomicInteger counter) {
            this.persistedCounter = counter;
        }

        @Override
        public void persist(SimpleDto dto, AppUser owner) {
            if (persistedCounter.get() > 0) {
                throw new RuntimeException("business logic blew up");
            }
            persistedCounter.incrementAndGet();
        }
    }
}
