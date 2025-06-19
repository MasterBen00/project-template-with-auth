package com.beniamin.projecttemplatewithauth.repository;

import com.beniamin.projecttemplatewithauth.entity.Role;
import com.beniamin.projecttemplatewithauth.entity.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(RoleName name);
}

