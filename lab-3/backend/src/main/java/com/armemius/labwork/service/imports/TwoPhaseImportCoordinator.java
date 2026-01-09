package com.armemius.labwork.service.imports;

import com.armemius.labwork.data.domain.AppUser;
import com.armemius.labwork.data.dto.imports.ImportResultDto;
import com.moandjiezana.toml.Toml;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class TwoPhaseImportCoordinator {

    private final Validator validator;

    public <T> ImportResultDto process(
            MultipartFile file,
            AppUser currentUser,
            ImportWorkflow<T> workflow,
            TwoPhaseHooks hooks
    ) {
        ImportResultDto result = new ImportResultDto();
        result.setSuccess(false);
        result.setProcessedCount(0);
        result.setSuccessCount(0);

        TwoPhaseHooks safeHooks = hooks == null ? TwoPhaseHooks.noop() : hooks;

        try {
            safeHooks.onPrepare();

            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            Toml toml = new Toml().read(content);

            List<Map<String, Object>> data = workflow.read(toml);
            if (data == null || data.isEmpty()) {
                result.addError("No " + workflow.sectionName() + " found in TOML file");
                safeHooks.onRollback();
                markRollback();
                return result;
            }

            result.setProcessedCount(data.size());

            List<T> prepared = new ArrayList<>();
            for (int i = 0; i < data.size(); i++) {
                Map<String, Object> entry = data.get(i);
                try {
                    T dto = workflow.parse(entry);

                    String customError = workflow.validate(dto, i);
                    if (customError != null) {
                        result.addError(workflow.itemName() + " #" + (i + 1) + ": " + customError);
                        safeHooks.onRollback();
                        markRollback();
                        return result;
                    }

                    Set<ConstraintViolation<T>> violations = validator.validate(dto);
                    if (!violations.isEmpty()) {
                        String errors = violations.stream()
                                .map(ConstraintViolation::getMessage)
                                .collect(Collectors.joining(", "));
                        result.addError(workflow.itemName() + " #" + (i + 1) + ": " + errors);
                        safeHooks.onRollback();
                        markRollback();
                        return result;
                    }

                    prepared.add(dto);
                } catch (Exception e) {
                    result.addError(workflow.itemName() + " #" + (i + 1) + ": " + e.getMessage());
                    safeHooks.onRollback();
                    markRollback();
                    return result;
                }
            }

            for (int i = 0; i < prepared.size(); i++) {
                try {
                    workflow.persist(prepared.get(i), currentUser);
                    result.setSuccessCount(result.getSuccessCount() + 1);
                } catch (Exception e) {
                    result.addError(workflow.itemName() + " #" + (i + 1) + ": " + e.getMessage());
                    safeHooks.onRollback();
                    markRollback();
                    return result;
                }
            }

            result.setSuccess(true);
            safeHooks.onCommit();

        } catch (IOException e) {
            result.addError("Error reading file: " + e.getMessage());
            result.setSuccess(false);
            safeHooks.onRollback();
            markRollback();
        } catch (Exception e) {
            result.addError("Error importing " + workflow.sectionName() + ": " + e.getMessage());
            result.setSuccess(false);
            safeHooks.onRollback();
            markRollback();
        }

        if (result.isSuccess()) {
            result.setFileS3Key(safeHooks.fileS3Key());
        } else {
            result.setFileS3Key(null);
        }
        return result;
    }

    private void markRollback() {
        try {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        } catch (Exception ignored) {
            // No active transaction
        }
    }

    public static class TwoPhaseHooks {
        private final Runnable prepare;
        private final Runnable commit;
        private final Runnable rollback;
        private final Callable<String> getFileS3Key;

        private TwoPhaseHooks(Runnable prepare, Runnable commit, Runnable rollback, Callable<String> getFileS3Key) {
            this.prepare = prepare;
            this.commit = commit;
            this.rollback = rollback;
            this.getFileS3Key = getFileS3Key;
        }

        public static TwoPhaseHooks of(Runnable prepare, Runnable commit, Runnable rollback, Callable<String> getFileS3Key) {
            return new TwoPhaseHooks(prepare, commit, rollback, getFileS3Key);
        }

        public static TwoPhaseHooks noop() {
            return new TwoPhaseHooks(() -> {}, () -> {}, () -> {}, () -> null);
        }

        public void onPrepare() {
            prepare.run();
        }

        public void onCommit() {
            commit.run();
        }

        public void onRollback() {
            rollback.run();
        }

        public String fileS3Key() {
            try {
                return getFileS3Key.call();
            } catch (Exception ignored) {
                return null;
            }
        }
    }
}
