package com.plateforme.educational.repository;

import com.plateforme.educational.entity.ChatMessage;
import com.plateforme.educational.entity.Course;
import com.plateforme.educational.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    
    List<ChatMessage> findByStudentAndCourseOrderByTimestampAsc(User student, Course course);
    
    List<ChatMessage> findByStudentOrderByTimestampDesc(User student);
    
    List<ChatMessage> findByStudentAndCourseOrderByTimestampDesc(User student, Course course);
}
