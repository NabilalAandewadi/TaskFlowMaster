package com.taskflow.controller;

import com.taskflow.dto.request.CreateTeamRequest;
import com.taskflow.dto.response.ApiResponse;
import com.taskflow.dto.response.TeamResponse;
import com.taskflow.security.UserPrincipal;
import com.taskflow.service.impl.TeamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
@Tag(name = "Teams", description = "Team / project management")
@SecurityRequirement(name = "bearerAuth")
public class TeamController {

    private final TeamService teamService;

    @PostMapping
    @Operation(summary = "Create a new team")
    public ResponseEntity<ApiResponse<TeamResponse>> createTeam(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateTeamRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Team created", teamService.createTeam(principal, request)));
    }

    @GetMapping
    @Operation(summary = "List teams the current user belongs to")
    public ResponseEntity<ApiResponse<Page<TeamResponse>>> getMyTeams(
            @AuthenticationPrincipal UserPrincipal principal,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(teamService.getMyTeams(principal, pageable)));
    }

    @GetMapping("/{teamId}")
    @Operation(summary = "Get a team by ID")
    public ResponseEntity<ApiResponse<TeamResponse>> getTeam(
            @PathVariable Long teamId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(teamService.getTeam(teamId, principal)));
    }

    @PostMapping("/{teamId}/members/{userId}")
    @Operation(summary = "Add a member to a team (owner only)")
    public ResponseEntity<ApiResponse<TeamResponse>> addMember(
            @PathVariable Long teamId,
            @PathVariable Long userId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(
            ApiResponse.success("Member added", teamService.addMember(teamId, userId, principal)));
    }

    @DeleteMapping("/{teamId}/members/{userId}")
    @Operation(summary = "Remove a member from a team (owner only)")
    public ResponseEntity<ApiResponse<TeamResponse>> removeMember(
            @PathVariable Long teamId,
            @PathVariable Long userId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(
            ApiResponse.success("Member removed", teamService.removeMember(teamId, userId, principal)));
    }

    @DeleteMapping("/{teamId}")
    @Operation(summary = "Archive / deactivate a team (owner only)")
    public ResponseEntity<ApiResponse<Void>> deleteTeam(
            @PathVariable Long teamId,
            @AuthenticationPrincipal UserPrincipal principal) {
        teamService.deleteTeam(teamId, principal);
        return ResponseEntity.ok(ApiResponse.success("Team archived", null));
    }
}
