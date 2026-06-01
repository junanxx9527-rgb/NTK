package com.campushub.identity.web;
import com.campushub.auth.CurrentUser;

import com.campushub.common.error.DomainException;
import com.campushub.identity.domain.AppUser;
import com.campushub.identity.domain.Enrollment;
import com.campushub.identity.domain.UserTag;
import com.campushub.identity.repo.AppUserRepository;
import com.campushub.identity.repo.EnrollmentRepository;
import com.campushub.identity.repo.UserTagRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 当前用户视图：身份 + 标签（只读）+ 选课关系。
 * 标签无任何写接口——硬性身份用户不可自主修改。
 */
@RestController
@RequestMapping("/api/v1")
public class MeController {

    private final AppUserRepository userRepo;
    private final UserTagRepository tagRepo;
    private final EnrollmentRepository enrollRepo;

    public MeController(AppUserRepository userRepo, UserTagRepository tagRepo, EnrollmentRepository enrollRepo) {
        this.userRepo = userRepo;
        this.tagRepo = tagRepo;
        this.enrollRepo = enrollRepo;
    }

    @GetMapping("/me")
    public Map<String, Object> me(@CurrentUser Long userId,
                                  @RequestParam(defaultValue = "2026S") String term) {
        AppUser u = userRepo.findById(userId).orElseThrow(() -> new DomainException("用户不存在"));
        List<String> tags = tagRepo.findByUserId(userId).stream().map(UserTag::getTagKey).toList();
        List<Map<String, Object>> courses = enrollRepo.findByStudentIdAndTerm(userId, term).stream()
                .map(e -> Map.<String, Object>of(
                        "subject", e.getSubject(),
                        "teacherId", e.getTeacherId(),
                        "term", e.getTerm()))
                .toList();
        return Map.of(
                "id", u.getId(),
                "realName", u.getRealName(),
                "userNo", u.getUserNo() == null ? "" : u.getUserNo(),
                "verified", u.isVerified(),
                "schoolId", u.getSchoolId() == null ? 0 : u.getSchoolId(),
                "collegeId", u.getCollegeId() == null ? 0 : u.getCollegeId(),
                "classId", u.getClassId() == null ? 0 : u.getClassId(),
                "tags", tags,          // 只读
                "courses", courses
        );
    }
}
