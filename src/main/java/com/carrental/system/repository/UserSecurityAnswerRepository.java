package com.carrental.system.repository;

import com.carrental.system.entity.User;
import com.carrental.system.entity.UserSecurityAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserSecurityAnswerRepository extends JpaRepository<UserSecurityAnswer, Long> {
    List<UserSecurityAnswer> findByUser(User user);
    Optional<UserSecurityAnswer> findByUserAndQuestionId(User user, Long questionId);
}