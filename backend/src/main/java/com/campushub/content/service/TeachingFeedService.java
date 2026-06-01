package com.campushub.content.service;

import com.campushub.content.domain.ContentItem;
import com.campushub.content.repo.ContentItemRepository;
import com.campushub.identity.domain.Enrollment;
import com.campushub.identity.repo.AppUserRepository;
import com.campushub.identity.repo.EnrollmentRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 教学栏：按学生选课关系分「科目 + 老师」子栏，每个子栏只装该课内容。
 * 可见性与子栏分组共用 enrollment 单一事实源。
 */
@Service
public class TeachingFeedService {

    private final EnrollmentRepository enrollRepo;
    private final ContentItemRepository contentRepo;
    private final AppUserRepository userRepo;

    public TeachingFeedService(EnrollmentRepository enrollRepo, ContentItemRepository contentRepo,
                               AppUserRepository userRepo) {
        this.enrollRepo = enrollRepo;
        this.contentRepo = contentRepo;
        this.userRepo = userRepo;
    }

    public List<Map<String, Object>> teachingColumns(Long userId, String term) {
        List<Map<String, Object>> columns = new ArrayList<>();
        for (Enrollment e : enrollRepo.findByStudentIdAndTerm(userId, term)) {
            List<ContentItem> items = contentRepo.findVisibleTeaching(
                    userId, e.getTeacherId(), e.getSubject(), e.getTerm());
            String teacherName = userRepo.findById(e.getTeacherId())
                    .map(u -> u.getRealName()).orElse("老师");
            columns.add(Map.of(
                    "subject", e.getSubject(),
                    "teacherId", e.getTeacherId(),
                    "teacherName", teacherName,
                    "count", items.size(),
                    "items", items
            ));
        }
        return columns;
    }
}
