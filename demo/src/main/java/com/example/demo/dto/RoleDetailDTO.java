package com.example.demo.dto;

import com.example.demo.entity.Permission;
import com.example.demo.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Comparator;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RoleDetailDTO extends RoleDTO {
    private List<PermissionDTO> permissions;

    public static RoleDetailDTO fromEntity(Role entity) {
        if (entity == null) {
            return null;
        }
        List<PermissionDTO> permissions = entity.getPermissions().stream()
                .sorted(Comparator.comparing(Permission::getCode))
                .map(PermissionDTO::fromEntity)
                .toList();
        return of(entity, permissions);
    }

    public static RoleDetailDTO of(Role entity, List<PermissionDTO> permissions) {
        RoleDetailDTO dto = new RoleDetailDTO();
        dto.fill(entity);
        dto.setPermissions(permissions);
        return dto;
    }
}
