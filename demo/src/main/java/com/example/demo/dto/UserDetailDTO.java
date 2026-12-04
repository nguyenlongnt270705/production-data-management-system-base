package com.example.demo.dto;

import com.example.demo.entity.User;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserDetailDTO extends UserDTO {
    private List<PermissionDTO> permissions;
    /** Public MinIO URL; null nếu chưa có avatar. */
    private String avatarUrl;

    public static UserDetailDTO of(User entity, List<PermissionDTO> permissions, String avatarUrl) {
        UserDetailDTO dto = new UserDetailDTO();
        dto.fill(entity);
        dto.setPermissions(permissions);
        dto.setAvatarUrl(avatarUrl);
        return dto;
    }
}
