package dev.incidentflow.api.service;

import dev.incidentflow.api.dto.TeamResponse;
import dev.incidentflow.api.dto.UserDetailResponse;
import dev.incidentflow.api.entity.Team;
import dev.incidentflow.api.entity.UserAccount;
import dev.incidentflow.api.repository.TeamRepository;
import dev.incidentflow.api.repository.UserAccountRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consulta de usuarios y equipos para la asignación.
 */
@Service
public class DirectoryService {

    private final UserAccountRepository userAccountRepository;
    private final TeamRepository teamRepository;

    public DirectoryService(UserAccountRepository userAccountRepository, TeamRepository teamRepository) {
        this.userAccountRepository = userAccountRepository;
        this.teamRepository = teamRepository;
    }

    /**
     * Lista los usuarios y su equipo.
     *
     * @return usuarios ordenados por nombre
     */
    @Transactional(readOnly = true)
    public List<UserDetailResponse> listUsers() {
        return userAccountRepository.findAllByOrderByDisplayNameAsc().stream()
                .map(this::toUserDetail)
                .toList();
    }

    /**
     * Lista los equipos.
     *
     * @return equipos ordenados por nombre
     */
    @Transactional(readOnly = true)
    public List<TeamResponse> listTeams() {
        return teamRepository.findAllByOrderByNameAsc().stream()
                .map(team -> new TeamResponse(team.getId(), team.getName()))
                .toList();
    }

    private UserDetailResponse toUserDetail(UserAccount user) {
        Team team = user.getTeam();
        TeamResponse teamResponse = team == null ? null : new TeamResponse(team.getId(), team.getName());
        return new UserDetailResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole(), teamResponse);
    }
}
