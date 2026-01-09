package com.armemius.labwork.service.crud;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.armemius.labwork.data.domain.AppUser;
import com.armemius.labwork.data.domain.Organization;
import com.armemius.labwork.data.dto.objects.OrganizationDto;
import com.armemius.labwork.data.repository.OrganizationRepository;
import com.armemius.labwork.service.abstractions.CommonService;
import com.armemius.labwork.service.mapper.OrganizationMapperService;

@Service
public class OrganizationCommonService extends CommonService<Organization, OrganizationDto> {

    private final OrganizationRepository organizationRepository;

    @Autowired
    public OrganizationCommonService(OrganizationRepository repository, OrganizationMapperService mapper) {
        super(repository, mapper);
        this.organizationRepository = repository;
    }

    @Override
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public OrganizationDto create(OrganizationDto dto, AppUser owner) {
        Organization entity = mapper.toEntity(dto);
        entity.setOwner(owner);
        Organization saved = organizationRepository.saveWithValidation(entity);
        return mapper.toDto(saved);
    }

    @Override
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public OrganizationDto update(Long id, OrganizationDto dto) {
        Organization entity = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Entity not found with id " + id));
        updateEntityFromDto(entity, dto);
        Organization saved = organizationRepository.saveWithValidation(entity);
        return mapper.toDto(saved);
    }

    public Page<OrganizationDto> getAllWithFilter(PageRequest page, String filter) {
        if (filter == null || filter.isEmpty()) {
            return super.getAll(page);
        }
        return organizationRepository.findAllByName(filter, page).map(mapper::toDto);
    }

    public Long getTotalWithFilter(String filter) {
        if (filter == null || filter.isEmpty()) {
            return super.getTotal();
        }
        return organizationRepository.countAllByName(filter);
    }
}
