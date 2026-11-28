package com.cnhsk.learning.placementadmin.web;

import com.cnhsk.auth.api.AuthApi;
import com.cnhsk.learning.exam.PlacementFormBuilder;
import com.cnhsk.learning.exam.PlacementFormBuilder.BuildResult;
import com.cnhsk.learning.exam.PlacementFormBuilder.Pool;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Content editors prepare the placement test: five forms built from approved questions imported by CSV. */
@RestController
@RequestMapping(value = "/api/admin/placement", produces = MediaType.APPLICATION_JSON_VALUE)
public class PlacementAdminController {
    private final PlacementFormBuilder forms;
    private final AuthApi auth;

    public PlacementAdminController(PlacementFormBuilder forms, AuthApi auth) {
        this.forms = forms;
        this.auth = auth;
    }

    @GetMapping("/pool")
    @Operation(operationId = "getPlacementPool", tags = "placement-admin")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "401", description = "Chưa đăng nhập"),
            @ApiResponse(responseCode = "403", description = "Không có quyền")})
    public Pool pool() {
        return forms.pool();
    }

    @PostMapping("/forms")
    @Operation(operationId = "buildPlacementForms", tags = "placement-admin")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Đề đã tạo hoặc giữ nguyên"),
            @ApiResponse(responseCode = "401", description = "Chưa đăng nhập"),
            @ApiResponse(responseCode = "403", description = "Không có quyền hoặc CSRF"),
            @ApiResponse(responseCode = "422", description = "PLACEMENT_BANK_INSUFFICIENT")})
    public BuildResult build(@RequestHeader(name = "X-XSRF-TOKEN", required = false) String xsrfToken) {
        return forms.build(auth.currentUser().userId());
    }
}
