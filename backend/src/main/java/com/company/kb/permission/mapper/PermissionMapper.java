package com.company.kb.permission.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.kb.permission.entity.UserPermission;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PermissionMapper extends BaseMapper<UserPermission> {
}
