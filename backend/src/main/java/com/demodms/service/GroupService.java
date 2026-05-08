package com.demodms.service;

import com.demodms.model.User;
import com.demodms.model.UserGroup;
import com.demodms.repository.GroupRepository;
import com.demodms.repository.UserRepository;
import com.demodms.util.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GroupService {

    private final GroupRepository groupRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    @Transactional
    public UserGroup create(String name, String description, UUID userId) {
        if (groupRepository.existsByName(name)) throw ApiException.conflict("Gruppenname vergeben.");
        UserGroup group = UserGroup.builder().name(name).description(description).build();
        group = groupRepository.save(group);
        auditService.log(userId, "create", "GROUP", group.getId());
        return group;
    }

    @Transactional(readOnly = true)
    public List<UserGroup> getAll() { return groupRepository.findAll(); }

    @Transactional(readOnly = true)
    public UserGroup getById(UUID id) {
        return groupRepository.findById(id).orElseThrow(() -> ApiException.notFound("Group", id));
    }

    @Transactional
    public UserGroup update(UUID id, String name, String description, UUID userId) {
        UserGroup group = getById(id);
        if (name != null) group.setName(name);
        if (description != null) group.setDescription(description);
        auditService.log(userId, "update", "GROUP", id);
        return groupRepository.save(group);
    }

    @Transactional
    public void addMember(UUID groupId, UUID memberId, UUID userId) {
        UserGroup group = getById(groupId);
        User member = userRepository.findById(memberId)
            .orElseThrow(() -> ApiException.notFound("User", memberId));
        member.getGroups().add(group);
        userRepository.save(member);
        auditService.log(userId, "add_member", "GROUP", groupId);
    }

    @Transactional
    public void removeMember(UUID groupId, UUID memberId, UUID userId) {
        UserGroup group = getById(groupId);
        User member = userRepository.findById(memberId)
            .orElseThrow(() -> ApiException.notFound("User", memberId));
        member.getGroups().remove(group);
        userRepository.save(member);
        auditService.log(userId, "remove_member", "GROUP", groupId);
    }

    @Transactional
    public void delete(UUID id, UUID userId) {
        groupRepository.deleteById(id);
        auditService.log(userId, "delete", "GROUP", id);
    }
}
