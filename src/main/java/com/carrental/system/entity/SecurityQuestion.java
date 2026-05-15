package com.carrental.system.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "security_questions")
public class SecurityQuestion {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "question_text", nullable = false, unique = true)
    private String questionText;
    
    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<UserSecurityAnswer> userAnswers = new ArrayList<>();

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getQuestionText() {
		return questionText;
	}

	public void setQuestionText(String questionText) {
		this.questionText = questionText;
	}

	public List<UserSecurityAnswer> getUserAnswers() {
		return userAnswers;
	}

	public void setUserAnswers(List<UserSecurityAnswer> userAnswers) {
		this.userAnswers = userAnswers;
	}
}