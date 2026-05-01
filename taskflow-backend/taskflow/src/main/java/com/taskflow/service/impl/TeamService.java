package com.taskflow.service.impl;

import com.taskflow.dto.request.CreateTeamRequest;
import com.taskflow.dto.response.TeamResponse;
import com.taskflow.dto.response.UserResponse;
import com.taskflow.exception.AccessDeniedException;
import com.taskflow.exception.BadRequestException;
import com.taskflow.exception.ResourceNotFoundException;
import com.taskflow.model.Team;
import com.taskflow.model.User;
import com.taskflow.repository.TeamRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.security.UserPrincipal;
import com.taskflow.util.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Business logic for team/project creation, membership, and retrieval.
 */
@Service
@RequiredArgsConstructor
public class TeamService {

    private final TeamRepository teamRepository;
    private final TaskRepository taskRepository;
    private final UserService userService;
    private final UserMapper userMapper;

    @Transactional
    public TeamResponse createTeam(UserPrincipal principal, CreateTeamRequest request) {
        User owner = userService.getUser(principal.getId());
        String slug = generateUniqueSlug(request.getName());

        Team team = Team.builder()
            .name(request.getName())
            .slug(slug)
            .description(request.getDescription())
            .owner(owner)
            .build();

        team.getMembers().add(owner); // owner is automatically a member
        teamRepository.save(team);
        return toResponse(team);
    }

    @Transactional(readOnly = true)
    public Page<TeamResponse> getMyTeams(UserPrincipal principal, Pageable pageable) {
        User user = userService.getUser(principal.getId());
        return teamRepository.findByMember(user, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public TeamResponse getTeam(Long teamId, UserPrincipal principal) {
        Team team = getTeamById(teamId);
        requireMember(team, principal.getId());
        return toResponse(team);
    }

    @Transactional
    public TeamResponse addMember(Long teamId, Long userId, UserPrincipal principal) {
        Team team = getTeamById(teamId);
        requireOwner(team, principal.getId());

        User newMember = userService.getUser(userId);
        if (team.getMembers().contains(newMember)) {
            throw new BadRequestException("User is already a member of this team");
        }
        team.getMembers().add(newMember);
        return toResponse(teamRepository.save(team));
    }

    @Transactional
    public TeamResponse removeMember(Long teamId, Long userId, UserPrincipal principal) {
        Team team = getTeamById(teamId);
        requireOwner(team, principal.getId());

        if (team.getOwner().getId().equals(userId)) {
            throw new BadRequestException("Cannot remove the team owner from the team");
        }
        team.getMembers().removeIf(m -> m.getId().equals(userId));
        return toResponse(teamRepository.save(team));
    }

    @Transactional
    public void deleteTeam(Long teamId, UserPrincipal principal) {
        Team team = getTeamById(teamId);
        requireOwner(team, principal.getId());
        team.setActive(false);
        teamRepository.save(team);
    }

    // ------------------------------------------------------------------ helpers
    public Team getTeamById(Long id) {
        return teamRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Team", id));
    }

    public void requireMember(Team team, Long userId) {
        boolean isMember = teamRepository.isMember(team.getId(), userId);
        if (!isMember) {
            throw new AccessDeniedException("You are not a member of this team");
        }
    }

    public void requireOwner(Team team, Long userId) {
        if (!team.getOwner().getId().equals(userId)) {
            throw new AccessDeniedException("Only the team owner can perform this action");
        }
    }

    private String generateUniqueSlug(String name) {
        String base = Normalizer.normalize(name, Normalizer.Form.NFD)
            .replaceAll("[^\\p{ASCII}]", "")
            .toLowerCase()
            .trim()
            .replaceAll("[^a-z0-9]+", "-")
            .replaceAll("^-|-$", "");

        String slug = base;
        int suffix = 1;
        while (teamRepository.existsBySlug(slug)) {
            slug = base + "-" + suffix++;
        }
        return slug;
    }

    private TeamResponse toResponse(Team team) {
        List<UserResponse> members = team.getMembers().stream()
            .map(userMapper::toResponse)
            .collect(Collectors.toList());

        return TeamResponse.builder()
            .id(team.getId())
            .name(team.getName())
            .slug(team.getSlug())
            .description(team.getDescription())
            .owner(userMapper.toResponse(team.getOwner()))
            .members(members)
            .taskCount(team.getTasks().size())
            .createdAt(team.getCreatedAt())
            .updatedAt(team.getUpdatedAt())
            .build();
    }
}
