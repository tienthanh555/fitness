package com.projectd.nessfit.workout.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import com.projectd.nessfit.common.persistence.BaseEntity;

@Entity
@Table(name = "exercises")
public class Exercise extends BaseEntity {
    @Column(nullable = false, unique = true, length = 150)
    private String name;
    @Enumerated(EnumType.STRING) @Column(name = "muscle_group", nullable = false, length = 30)
    private MuscleGroup muscleGroup;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    private Equipment equipment;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private Difficulty difficulty;
    @Enumerated(EnumType.STRING) @Column(name = "tracking_type", nullable = false, length = 10)
    private TrackingType trackingType;
    @Column(name = "instructions_json", nullable = false, columnDefinition = "text")
    private String instructionsJson;
    @Column(nullable = false)
    private boolean active;

    protected Exercise() { }

    public Exercise(String name, MuscleGroup muscleGroup, Equipment equipment, Difficulty difficulty,
            TrackingType trackingType, String instructionsJson, boolean active) {
        update(name, muscleGroup, equipment, difficulty, trackingType, instructionsJson, active);
    }

    public void update(String name, MuscleGroup muscleGroup, Equipment equipment, Difficulty difficulty,
            TrackingType trackingType, String instructionsJson, boolean active) {
        this.name = name;
        this.muscleGroup = muscleGroup;
        this.equipment = equipment;
        this.difficulty = difficulty;
        this.trackingType = trackingType;
        this.instructionsJson = instructionsJson;
        this.active = active;
    }

    public String getName() { return name; }
    public MuscleGroup getMuscleGroup() { return muscleGroup; }
    public Equipment getEquipment() { return equipment; }
    public Difficulty getDifficulty() { return difficulty; }
    public TrackingType getTrackingType() { return trackingType; }
    public String getInstructionsJson() { return instructionsJson; }
    public boolean isActive() { return active; }
}
