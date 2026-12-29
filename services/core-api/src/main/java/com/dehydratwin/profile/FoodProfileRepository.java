package com.dehydratwin.profile;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FoodProfileRepository extends JpaRepository<FoodProfile, Long> {

    List<FoodProfile> findAllByOrderByIdAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
