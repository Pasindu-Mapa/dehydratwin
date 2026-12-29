package com.dehydratwin.profile;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MachineProfileRepository extends JpaRepository<MachineProfile, Long> {

    List<MachineProfile> findAllByOrderByIdAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
