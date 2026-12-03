package com.projectd.nessfit.workout.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.projectd.nessfit.workout.domain.Difficulty;
import com.projectd.nessfit.workout.domain.Equipment;
import com.projectd.nessfit.workout.domain.Exercise;
import com.projectd.nessfit.workout.domain.MuscleGroup;

public interface ExerciseRepository extends JpaRepository<Exercise, UUID> {
    Optional<Exercise> findByNameIgnoreCase(String name);

    @Query("""
            select e from Exercise e
            where e.active = true
              and (:query = '' or lower(e.name) like lower(concat('%', :query, '%')))
              and (:muscleGroup is null or e.muscleGroup = :muscleGroup)
              and (:equipment is null or e.equipment = :equipment)
              and (:difficulty is null or e.difficulty = :difficulty)
            order by e.name asc
            """)
    Page<Exercise> searchActive(@Param("query") String query, @Param("muscleGroup") MuscleGroup muscleGroup,
            @Param("equipment") Equipment equipment, @Param("difficulty") Difficulty difficulty, Pageable pageable);

    Page<Exercise> findByNameContainingIgnoreCase(String query, Pageable pageable);
}
