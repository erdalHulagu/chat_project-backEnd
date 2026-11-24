package com.sohbet.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sohbet.domain.Community;

@Repository
public interface CommunityRepository extends JpaRepository<Community, Long> {

}
