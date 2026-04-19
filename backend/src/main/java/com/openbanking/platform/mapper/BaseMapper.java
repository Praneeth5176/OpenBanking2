package com.openbanking.platform.mapper;

import com.openbanking.platform.dto.common.BaseDto;
import com.openbanking.platform.entity.BaseEntity;

public interface BaseMapper<E extends BaseEntity, D extends BaseDto> {

    D toDto(E entity);
}
