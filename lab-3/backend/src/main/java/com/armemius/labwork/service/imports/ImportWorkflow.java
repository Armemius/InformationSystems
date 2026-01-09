package com.armemius.labwork.service.imports;

import com.armemius.labwork.data.domain.AppUser;
import com.moandjiezana.toml.Toml;

import java.util.List;
import java.util.Map;

public interface ImportWorkflow<T> {

    String sectionName();

    String itemName();

    default List<Map<String, Object>> read(Toml toml) {
        return toml.getList(sectionName());
    }

    T parse(Map<String, Object> data);

    String validate(T dto, int index);

    void persist(T dto, AppUser owner);
}
