package com.example.demo.service;

import com.example.demo.dto.ProductionSessionDTO;
import com.example.demo.dto.request.SearchProductionSessionReq;
import com.example.demo.dto.request.SearchRequest;
import com.example.demo.dto.response.SearchResponse;
import com.example.demo.entity.ProductionSession;
import com.example.demo.repository.ProductionSessionRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ProductionSessionService {

    private final ProductionSessionRepository productionSessionRepository;

    @Transactional(readOnly = true)
    public SearchResponse<ProductionSessionDTO> search(SearchRequest<SearchProductionSessionReq> request) {
        SearchRequest<SearchProductionSessionReq> safe = request != null ? request : new SearchRequest<>();
        Specification<ProductionSession> spec = specification(safe.getFilter());

        int page = safe.getPagination() != null && safe.getPagination().getPage() != null
                ? Math.max(safe.getPagination().getPage(), 1) - 1
                : 0;
        int size = safe.getPagination() != null && safe.getPagination().getSize() != null
                ? Math.min(Math.max(safe.getPagination().getSize(), 1), 100)
                : 10;

        Pageable pageable;
        SearchRequest.Sort sort = safe.getSort();
        if (sort != null && StringUtils.hasText(sort.getField()) && StringUtils.hasText(sort.getOrder())) {
            Sort.Direction direction = "DESC".equalsIgnoreCase(sort.getOrder())
                    ? Sort.Direction.DESC
                    : Sort.Direction.ASC;
            pageable = PageRequest.of(page, size, Sort.by(direction, sort.getField()));
        } else {
            pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "modifiedDate"));
        }

        Page<ProductionSession> pageResult = productionSessionRepository.findAll(spec, pageable);
        List<ProductionSessionDTO> data = pageResult.getContent().stream()
                .map(ProductionSessionDTO::fromEntity)
                .toList();
        return new SearchResponse<>(data, pageResult.getTotalElements());
    }

    private Specification<ProductionSession> specification(SearchProductionSessionReq filter) {
        return (root, query, cb) -> {
            if (filter == null) {
                return cb.conjunction();
            }
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(filter.lineCode())) {
                predicates.add(cb.like(
                        cb.lower(root.get("lineCode")),
                        "%" + filter.lineCode().trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (StringUtils.hasText(filter.productName())) {
                predicates.add(cb.like(
                        cb.lower(root.get("productName")),
                        "%" + filter.productName().trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (filter.productionType() != null) {
                predicates.add(cb.equal(root.get("productionType"), filter.productionType()));
            }
            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }
            if (filter.productionDate() != null) {
                predicates.add(cb.equal(root.get("productionDate"), filter.productionDate()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
