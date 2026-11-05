package com.jobshield.model;

/**
 * IndicatorMatch — Represents a single detected suspicious recruitment warning sign.
 */
public class IndicatorMatch {
    private String id;
    private String name;
    private String severity; // "high", "medium", or "low"
    private int weight;      // Points contributed to raw score
    private String description;
    private String matchedText; // Context snippet around matched keyword

    public IndicatorMatch() {
    }

    public IndicatorMatch(String id, String name, String severity, int weight, String description, String matchedText) {
        this.id = id;
        this.name = name;
        this.severity = severity;
        this.weight = weight;
        this.description = description;
        this.matchedText = matchedText;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public int getWeight() {
        return weight;
    }

    public void setWeight(int weight) {
        this.weight = weight;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getMatchedText() {
        return matchedText;
    }

    public void setMatchedText(String matchedText) {
        this.matchedText = matchedText;
    }
}
