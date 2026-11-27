package com.jobshield.model;

import java.util.ArrayList;
import java.util.List;

/**
 * RiskResult — Holds the complete evaluation output for a job advertisement.
 * Matches the JSON keys expected by the frontend.
 */
public class RiskResult {
    private int score;
    private String category;
    private String categorySlug;
    private List<IndicatorMatch> findings = new ArrayList<>();
    private String summary;
    private String recommendation;

    public RiskResult() {
    }

    public RiskResult(int score, String category, String categorySlug, List<IndicatorMatch> findings, String summary, String recommendation) {
        this.score = score;
        this.category = category;
        this.categorySlug = categorySlug;
        this.findings = findings != null ? findings : new ArrayList<>();
        this.summary = summary;
        this.recommendation = recommendation;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getCategorySlug() {
        return categorySlug;
    }

    public void setCategorySlug(String categorySlug) {
        this.categorySlug = categorySlug;
    }

    public List<IndicatorMatch> getFindings() {
        return findings;
    }

    public void setFindings(List<IndicatorMatch> findings) {
        this.findings = findings;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getRecommendation() {
        return recommendation;
    }

    public void setRecommendation(String recommendation) {
        this.recommendation = recommendation;
    }
}
