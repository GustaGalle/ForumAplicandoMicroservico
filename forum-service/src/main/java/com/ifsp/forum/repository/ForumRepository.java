package com.ifsp.forum.repository;

import com.ifsp.forum.entidys.Forum;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ForumRepository extends JpaRepository<Forum, Long> {
}
