package com.campushub.search.repo;

import com.campushub.search.domain.Bookmark;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookmarkRepository extends JpaRepository<Bookmark, Bookmark.PK> {
    List<Bookmark> findByUserId(Long userId);
}
