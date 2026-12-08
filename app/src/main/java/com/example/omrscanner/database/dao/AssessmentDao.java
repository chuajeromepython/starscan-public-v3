package com.example.omrscanner.database.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.omrscanner.database.entities.AssessmentEntity;
import com.example.omrscanner.database.projections.AssessmentListRow;

import java.util.List;

/**
 * DAO for assessment operations.
 */
@Dao
public interface AssessmentDao {

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  void insert(AssessmentEntity assessment);

  @Update
  void update(AssessmentEntity assessment);

  @Delete
  void delete(AssessmentEntity assessment);

  @Query("SELECT * FROM assessments WHERE id = :id")
  AssessmentEntity getById(String id);

  @Query("SELECT * FROM assessments WHERE class_id = :classId ORDER BY created_at DESC")
  List<AssessmentEntity> getByClass(String classId);

  @Query("SELECT * FROM assessments WHERE class_id = :classId AND sheet_type = :sheetType ORDER BY created_at DESC")
  List<AssessmentEntity> getByClassAndSheetType(String classId, String sheetType);

  /** Used by assessment sync to find an already-synced local copy so re-syncing updates it instead of duplicating it. */
  @Query("SELECT * FROM assessments WHERE class_id = :classId AND server_assessment_id = :serverAssessmentId LIMIT 1")
  AssessmentEntity getByServerIdAndClass(String classId, int serverAssessmentId);

  /**
   * Fallback match for assessments that don't have a server_assessment_id yet —
   * either created locally in-app, or restored from a backup taken before this
   * field existed. Matched by title + sheet type within the same class so a
   * sync recognizes them as the same assessment instead of inserting a
   * duplicate card. Once matched, the caller should backfill server_assessment_id
   * so future syncs use the reliable id-based match instead.
   */
  @Query("SELECT * FROM assessments WHERE class_id = :classId AND server_assessment_id IS NULL "
          + "AND name = :name AND sheet_type = :sheetType LIMIT 1")
  AssessmentEntity getUnlinkedByNameAndClass(String classId, String name, String sheetType);

  @Query("SELECT COUNT(*) FROM assessments WHERE class_id = :classId")
  int countByClass(String classId);

  @Query("SELECT COUNT(*) FROM assessments a "
          + "JOIN classes c ON c.id = a.class_id "
          + "WHERE c.teacher_id = :teacherId")
  int countByTeacher(int teacherId);

  @Query("SELECT COUNT(*) FROM assessments")
  int countAll();

  /** Every assessment, unfiltered — used for full local backup export. */
  @Query("SELECT * FROM assessments")
  List<AssessmentEntity> getAllSync();

  /** Lightweight update — links an answer key to an assessment without touching other fields. */
  @Query("UPDATE assessments SET answer_key_id = :keyId WHERE id = :assessmentId")
  void setAnswerKey(String assessmentId, String keyId);

  /** Called when an answer key is deleted — nullifies all references to prevent stale links. */
  @Query("UPDATE assessments SET answer_key_id = NULL WHERE answer_key_id = :keyId")
  void clearAnswerKeyRef(String keyId);

  /** Returns all assessments that currently reference the given answer key. */
  @Query("SELECT * FROM assessments WHERE answer_key_id = :keyId")
  List<AssessmentEntity> getByAnswerKeyId(String keyId);

  @Query("SELECT a.id AS id, a.class_id AS classId, a.name AS name, "
          + "a.sheet_type AS sheetType, a.assessment_type AS assessmentType, a.exam_date AS examDate, "
          + "a.exam_date_epoch AS examDateEpoch, a.created_at AS createdAt, "
          + "a.answer_key_id AS answerKeyId, ak.name AS answerKeyName, "
          + "(c.grade || ' \u2014 ' || c.section) AS className, "
          + "COUNT(s.id) AS scanCount, "
          + "(SELECT COUNT(DISTINCT sl.lrn) FROM student_lrn sl WHERE sl.className = a.class_id) AS syncedStudentCount, "
          + "(SELECT COUNT(DISTINCT ans.scan_id) FROM answers ans "
          + "  JOIN scans s2 ON s2.id = ans.scan_id "
          + "  WHERE s2.assessment_id = a.id AND (LENGTH(ans.answer) > 1 OR ans.answer = '?')) AS needsCorrectionCount "
          + "FROM assessments a "
          + "LEFT JOIN scans s ON s.assessment_id = a.id "
          + "LEFT JOIN answer_keys ak ON ak.id = a.answer_key_id "
          + "LEFT JOIN classes c ON c.id = a.class_id "
          + "WHERE a.class_id = :classId "
          + "AND (:sheetTypeFilter IS NULL OR :sheetTypeFilter = '' OR a.sheet_type LIKE :sheetTypeFilter || '%') "
          + "AND (:assessmentTypeFilter IS NULL OR :assessmentTypeFilter = '' OR a.assessment_type = :assessmentTypeFilter) "
          + "AND (:search IS NULL OR :search = '' "
          + "OR a.name LIKE '%' || :search || '%' "
          + "OR a.sheet_type LIKE '%' || :search || '%' "
          + "OR a.exam_date LIKE '%' || :search || '%') "
          + "GROUP BY a.id "
          + "ORDER BY "
          + "CASE WHEN :sortKey = 'NEWEST' THEN a.created_at END DESC, "
          + "CASE WHEN :sortKey = 'OLDEST' THEN a.created_at END ASC, "
          + "CASE WHEN :sortKey = 'NAME_ASC' THEN a.name END COLLATE NOCASE ASC, "
          + "CASE WHEN :sortKey = 'NAME_DESC' THEN a.name END COLLATE NOCASE DESC, "
          + "CASE WHEN :sortKey = 'EXAM_DATE_NEWEST' THEN a.exam_date_epoch END DESC, "
          + "CASE WHEN :sortKey = 'EXAM_DATE_OLDEST' THEN a.exam_date_epoch END ASC, "
          + "a.created_at DESC")
  List<AssessmentListRow> queryAssessmentList(String classId, String sheetTypeFilter, String assessmentTypeFilter,
                                              String search, String sortKey);

  @Query("SELECT a.id AS id, a.class_id AS classId, a.name AS name, "
          + "a.sheet_type AS sheetType, a.assessment_type AS assessmentType, a.exam_date AS examDate, "
          + "a.exam_date_epoch AS examDateEpoch, a.created_at AS createdAt, "
          + "a.answer_key_id AS answerKeyId, ak.name AS answerKeyName, "
          + "(c.grade || ' \u2014 ' || c.section) AS className, "
          + "COUNT(s.id) AS scanCount, "
          + "(SELECT COUNT(DISTINCT sl.lrn) FROM student_lrn sl WHERE sl.className = a.class_id) AS syncedStudentCount, "
          + "(SELECT COUNT(DISTINCT ans.scan_id) FROM answers ans "
          + "  JOIN scans s2 ON s2.id = ans.scan_id "
          + "  WHERE s2.assessment_id = a.id AND (LENGTH(ans.answer) > 1 OR ans.answer = '?')) AS needsCorrectionCount "
          + "FROM assessments a "
          + "LEFT JOIN scans s ON s.assessment_id = a.id "
          + "LEFT JOIN answer_keys ak ON ak.id = a.answer_key_id "
          + "JOIN classes c ON c.id = a.class_id "
          + "WHERE c.teacher_id = :teacherId "
          + "AND (:sheetTypeFilter IS NULL OR :sheetTypeFilter = '' OR a.sheet_type LIKE :sheetTypeFilter || '%') "
          + "AND (:assessmentTypeFilter IS NULL OR :assessmentTypeFilter = '' OR a.assessment_type = :assessmentTypeFilter) "
          + "AND (:classIdFilter IS NULL OR :classIdFilter = '' OR a.class_id = :classIdFilter) "
          + "AND (:search IS NULL OR :search = '' "
          + "OR a.name LIKE '%' || :search || '%' "
          + "OR a.sheet_type LIKE '%' || :search || '%' "
          + "OR a.exam_date LIKE '%' || :search || '%') "
          + "GROUP BY a.id "
          + "ORDER BY "
          + "CASE WHEN :sortKey = 'NEWEST' THEN a.created_at END DESC, "
          + "CASE WHEN :sortKey = 'OLDEST' THEN a.created_at END ASC, "
          + "CASE WHEN :sortKey = 'NAME_ASC' THEN a.name END COLLATE NOCASE ASC, "
          + "CASE WHEN :sortKey = 'NAME_DESC' THEN a.name END COLLATE NOCASE DESC, "
          + "CASE WHEN :sortKey = 'EXAM_DATE_NEWEST' THEN a.exam_date_epoch END DESC, "
          + "CASE WHEN :sortKey = 'EXAM_DATE_OLDEST' THEN a.exam_date_epoch END ASC, "
          + "a.created_at DESC")
  List<AssessmentListRow> queryAllAssessments(int teacherId, String sheetTypeFilter, String assessmentTypeFilter,
                                              String classIdFilter, String search, String sortKey);
}