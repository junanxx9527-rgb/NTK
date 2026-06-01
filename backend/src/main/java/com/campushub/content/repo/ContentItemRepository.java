package com.campushub.content.repo;

import com.campushub.content.domain.ContentItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ContentItemRepository extends JpaRepository<ContentItem, Long> {

    List<ContentItem> findByPublisherIdOrderByCreatedAtDesc(Long publisherId);

    List<ContentItem> findByStatusAndCategory(String status, String category);

    /**
     * 受众匹配引擎读路径（查询期过滤）：
     * 取 PUBLISHED 内容中，存在任一受众规则命中该用户的条目。
     * 规则命中 = 组织维(ltree子树) ∧ 身份维(标签数组包含) ∧ 选课维(enrollment)，
     * 三维各自"为空即通过"，按紧急度→时间排序。:category 为空则跨栏目取全部。
     */
    @Query(value = """
        SELECT c.* FROM content_item c
        WHERE c.status = 'PUBLISHED'
          AND (:category IS NULL OR c.category = :category)
          AND EXISTS (
            SELECT 1 FROM audience_rule r WHERE r.content_id = c.id
              AND (r.org_id IS NULL OR EXISTS (
                    SELECT 1 FROM org_node uo, org_node ro
                    WHERE ro.id = r.org_id
                      AND uo.id = (SELECT COALESCE(class_id, home_org_id) FROM app_user WHERE id = :uid)
                      AND uo.path <@ ro.path))
              AND (cardinality(r.require_tags) = 0
                   OR r.require_tags <@ ARRAY(SELECT tag_key::text FROM user_tag WHERE user_id = :uid))
              AND (r.course_teacher_id IS NULL OR EXISTS (
                    SELECT 1 FROM enrollment e
                    WHERE e.student_id = :uid AND e.teacher_id = r.course_teacher_id
                      AND e.subject = r.course_subject AND e.term = r.course_term))
          )
        ORDER BY CASE c.urgency WHEN 'URGENT' THEN 2 WHEN 'IMPORTANT' THEN 1 ELSE 0 END DESC,
                 c.published_at DESC NULLS LAST
        """, nativeQuery = true)
    List<ContentItem> findVisibleForUser(@Param("uid") Long uid, @Param("category") String category);

    /**
     * 合并去重受众规模：某内容全部规则命中的去重 ACTIVE 用户数。
     * 用于审核路由的风险分（按合并受众而非单条规则，防拆分规避），
     * 也是 M6 写期扇出的收件人基数。
     */
    @Query(value = """
        SELECT count(DISTINCT u.id) FROM app_user u
        WHERE u.lifecycle = 'ACTIVE' AND EXISTS (
          SELECT 1 FROM audience_rule r WHERE r.content_id = :cid
            AND (r.org_id IS NULL OR EXISTS (
                  SELECT 1 FROM org_node uo, org_node ro
                  WHERE ro.id = r.org_id
                    AND uo.id = COALESCE(u.class_id, u.home_org_id)
                    AND uo.path <@ ro.path))
            AND (cardinality(r.require_tags) = 0
                 OR r.require_tags <@ ARRAY(SELECT tag_key::text FROM user_tag WHERE user_id = u.id))
            AND (r.course_teacher_id IS NULL OR EXISTS (
                  SELECT 1 FROM enrollment e
                  WHERE e.student_id = u.id AND e.teacher_id = r.course_teacher_id
                    AND e.subject = r.course_subject AND e.term = r.course_term))
        )
        """, nativeQuery = true)
    long countRecipients(@Param("cid") Long contentId);

    /** 某发布者近 24h 已发布内容数（防拆分：累计受众的近似闸门） */
    @Query(value = "SELECT count(*) FROM content_item WHERE publisher_id = :pid AND created_at > now() - interval '24 hours'",
           nativeQuery = true)
    long countRecentByPublisher(@Param("pid") Long publisherId);

    /** 收件人 ID 列表：写期扇出（送达保证）用，与 countRecipients 同口径。 */
    @Query(value = """
        SELECT u.id FROM app_user u
        WHERE u.lifecycle = 'ACTIVE' AND EXISTS (
          SELECT 1 FROM audience_rule r WHERE r.content_id = :cid
            AND (r.org_id IS NULL OR EXISTS (
                  SELECT 1 FROM org_node uo, org_node ro
                  WHERE ro.id = r.org_id AND uo.id = COALESCE(u.class_id, u.home_org_id)
                    AND uo.path <@ ro.path))
            AND (cardinality(r.require_tags) = 0
                 OR r.require_tags <@ ARRAY(SELECT tag_key::text FROM user_tag WHERE user_id = u.id))
            AND (r.course_teacher_id IS NULL OR EXISTS (
                  SELECT 1 FROM enrollment e
                  WHERE e.student_id = u.id AND e.teacher_id = r.course_teacher_id
                    AND e.subject = r.course_subject AND e.term = r.course_term))
        )
        """, nativeQuery = true)
    List<Long> findRecipientIds(@Param("cid") Long contentId);

    /** 全文（中文走 pg_trgm 模糊）搜索：仅在该用户可见范围内检索。 */
    @Query(value = """
        SELECT c.* FROM content_item c
        WHERE c.status = 'PUBLISHED' AND c.search_text ILIKE '%' || :q || '%'
          AND EXISTS (
            SELECT 1 FROM audience_rule r WHERE r.content_id = c.id
              AND (r.org_id IS NULL OR EXISTS (
                    SELECT 1 FROM org_node uo, org_node ro
                    WHERE ro.id = r.org_id AND uo.id = COALESCE((SELECT class_id FROM app_user WHERE id=:uid),(SELECT home_org_id FROM app_user WHERE id=:uid))
                      AND uo.path <@ ro.path))
              AND (cardinality(r.require_tags) = 0
                   OR r.require_tags <@ ARRAY(SELECT tag_key::text FROM user_tag WHERE user_id = :uid))
              AND (r.course_teacher_id IS NULL OR EXISTS (
                    SELECT 1 FROM enrollment e
                    WHERE e.student_id = :uid AND e.teacher_id = r.course_teacher_id
                      AND e.subject = r.course_subject AND e.term = r.course_term)))
        ORDER BY c.published_at DESC NULLS LAST
        """, nativeQuery = true)
    List<ContentItem> searchVisible(@Param("uid") Long uid, @Param("q") String q);

    /** 教学栏某「科目+老师」子栏：该生选了此课且内容定向该课。 */
    @Query(value = """
        SELECT c.* FROM content_item c
        WHERE c.status = 'PUBLISHED' AND c.category = '教务通知'
          AND EXISTS (SELECT 1 FROM audience_rule r WHERE r.content_id = c.id
                      AND r.course_teacher_id = :tid AND r.course_subject = :subj AND r.course_term = :term)
          AND EXISTS (SELECT 1 FROM enrollment e WHERE e.student_id = :uid
                      AND e.teacher_id = :tid AND e.subject = :subj AND e.term = :term)
        ORDER BY CASE c.urgency WHEN 'URGENT' THEN 2 WHEN 'IMPORTANT' THEN 1 ELSE 0 END DESC,
                 c.published_at DESC NULLS LAST
        """, nativeQuery = true)
    List<ContentItem> findVisibleTeaching(@Param("uid") Long uid, @Param("tid") Long teacherId,
                                          @Param("subj") String subject, @Param("term") String term);
}
