package com.example.demo.controller;

import com.example.demo.dto.UserDTO;
import com.example.demo.dto.UserDetailDTO;
import com.example.demo.dto.request.*;
import com.example.demo.dto.response.ApiResponse;
import com.example.demo.dto.response.ExportResponse;
import com.example.demo.dto.response.SearchResponse;
import com.example.demo.excel.ImportExcelResult;
import com.example.demo.excel.ImportUserDTO;
import com.example.demo.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/search")
    public ResponseEntity<ApiResponse<SearchResponse<UserDTO>>> search(
            @RequestBody(required = false) SearchRequest<SearchUserReq> request) {
        return ResponseEntity.ok(ApiResponse.success(userService.search(request)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserDetailDTO>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(userService.getById(id)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        userService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PostMapping("/create")
    public ResponseEntity<ApiResponse<UserDetailDTO>> create(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(userService.create(request)));
    }

    @PostMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<UserDetailDTO>> update(
            @PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        return ResponseEntity.ok(ApiResponse.success(userService.update(id, request)));
    }

    /**
     * Sửa thông tin + avatar trong 1 request (tránh gọi /avatar trùng response).
     */
    @PostMapping(path = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UserDetailDTO>> updateWithAvatar(
            @PathVariable Long id,
            @Valid @RequestPart("data") UpdateUserRequest request,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success(userService.update(id, request, file)));
    }

    @PostMapping("/{id}/status")
    public ResponseEntity<ApiResponse<UserDTO>> changeStatus(
            @PathVariable Long id, @Valid @RequestBody ChangeUserStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.success(userService.changeStatus(id, request)));
    }

    @PostMapping("/{id}/assign-role-permission")
    public ResponseEntity<ApiResponse<UserDetailDTO>> assignRolePermission(
            @PathVariable Long id, @Valid @RequestBody AssignUserRolePermissionRequest request) {
        return ResponseEntity.ok(ApiResponse.success(userService.assignRolePermission(id, request)));
    }

    @PostMapping("/{id}/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(id, request);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PostMapping(path = "/{id}/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UserDetailDTO>> uploadAvatar(
            @PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success(userService.uploadAvatar(id, file)));
    }

    @PostMapping("/export")
    public ResponseEntity<ApiResponse<ExportResponse>> exportUsers(
            @RequestBody(required = false) ExportUserReq request
    ) {
        ExportResponse content = userService.export(request);
        return ResponseEntity.ok(ApiResponse.success(content));
    }

    @GetMapping("/import/template")
    public ResponseEntity<ApiResponse<ExportResponse>> downloadImportTemplate() {
        return ResponseEntity.ok(ApiResponse.success(userService.downloadImportTemplate()));
    }

    @PostMapping(path = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ImportExcelResult<ImportUserDTO>>> importUser(
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success(userService.importUser(file)));
    }
}
