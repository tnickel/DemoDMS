package com.demodms.service;

import com.demodms.model.User;
import com.demodms.model.UserGroup;
import com.demodms.util.ApiException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Import(com.demodms.config.TestVectorStoreConfig.class)
@Transactional
class GroupServiceTest {

    @Autowired private GroupService groupService;
    @Autowired private AuthService authService;
    @Autowired private UserService userService;

    @Test
    @DisplayName("Gruppe erstellen - Erfolg")
    void createGroupSuccess() {
        User admin = authService.register("admin_group", "admin_group@test.de", "pass");
        UserGroup group = groupService.create("TestGruppe", "Beschreibung", admin.getId());

        assertNotNull(group.getId());
        assertEquals("TestGruppe", group.getName());
    }

    @Test
    @DisplayName("Doppelter Gruppenname wird abgelehnt")
    void duplicateGroupName() {
        User admin = authService.register("admin_group2", "admin_group2@test.de", "pass");
        groupService.create("UniqueName", "Desc", admin.getId());
        
        assertThrows(ApiException.class, () -> 
            groupService.create("UniqueName", "Other", admin.getId()));
    }

    @Test
    @DisplayName("Mitglied hinzufügen und entfernen - Erfolg")
    void addAndRemoveMember() {
        User admin = authService.register("admin_group3", "admin_group3@test.de", "pass");
        User member = authService.register("member1", "member1@test.de", "pass");
        UserGroup group = groupService.create("MemberGroup", "Desc", admin.getId());

        groupService.addMember(group.getId(), member.getId(), admin.getId());
        
        User updatedMember = userService.getById(member.getId());
        assertTrue(updatedMember.getGroups().contains(group));

        groupService.removeMember(group.getId(), member.getId(), admin.getId());
        updatedMember = userService.getById(member.getId());
        assertFalse(updatedMember.getGroups().contains(group));
    }

    @Test
    @DisplayName("Gruppe löschen - Erfolg")
    void deleteGroup() {
        User admin = authService.register("admin_group4", "admin_group4@test.de", "pass");
        UserGroup group = groupService.create("DeleteGroup", "Desc", admin.getId());
        
        groupService.delete(group.getId(), admin.getId());
        assertThrows(ApiException.class, () -> groupService.getById(group.getId()));
    }
}
