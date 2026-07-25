package com.app.salon.service;

import static com.app.salon.service.ServiceDtos.*;

import com.app.salon.common.*;
import com.app.salon.common.BadRequestException;
import com.app.salon.common.CurrentUser;
import com.app.salon.common.ForbiddenException;
import com.app.salon.common.NotFoundException;
import com.app.salon.user.*;
import com.app.salon.user.Role;
import com.app.salon.user.UserAccount;
import java.math.BigDecimal;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BusinessServiceManager {
    private final BusinessServiceRepository services;
    private final CurrentUser current;

    public BusinessServiceManager(BusinessServiceRepository services, CurrentUser current) {
        this.services = services;
        this.current = current;
    }

    @Transactional
    public ServiceResponse create(ServiceRequest r, Authentication auth) {
        UserAccount p = provider(auth);
        BusinessService s =
                new BusinessService(
                        p, r.name().trim(), r.description().trim(), r.price(), r.durationMinutes());
        if (Boolean.FALSE.equals(r.active()))
            s.update(s.getName(), s.getDescription(), s.getPrice(), s.getDurationMinutes(), false);
        return ServiceResponse.from(services.save(s));
    }

    @Transactional
    public ServiceResponse update(Long id, ServiceRequest r, Authentication auth) {
        BusinessService s = require(id);
        own(s, provider(auth));
        s.update(
                r.name().trim(),
                r.description().trim(),
                r.price(),
                r.durationMinutes(),
                r.active() == null || r.active());
        return ServiceResponse.from(s);
    }

    @Transactional
    public void delete(Long id, Authentication auth) {
        BusinessService s = require(id);
        own(s, provider(auth));
        s.update(s.getName(), s.getDescription(), s.getPrice(), s.getDurationMinutes(), false);
    }

    @Transactional(readOnly = true)
    public ServiceResponse get(Long id) {
        return ServiceResponse.from(require(id));
    }

    @Transactional(readOnly = true)
    public Page<ServiceResponse> search(
            String q,
            BigDecimal min,
            BigDecimal max,
            Long providerId,
            Boolean active,
            Pageable pageable) {
        if (min != null && max != null && min.compareTo(max) > 0)
            throw new BadRequestException("minPrice must not exceed maxPrice");
        Specification<BusinessService> spec = Specification.where(null);
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase() + "%";
            spec =
                    spec.and(
                            (root, cq, cb) ->
                                    cb.or(
                                            cb.like(cb.lower(root.get("name")), like),
                                            cb.like(cb.lower(root.get("description")), like)));
        }
        if (min != null)
            spec = spec.and((root, cq, cb) -> cb.greaterThanOrEqualTo(root.get("price"), min));
        if (max != null)
            spec = spec.and((root, cq, cb) -> cb.lessThanOrEqualTo(root.get("price"), max));
        if (providerId != null)
            spec = spec.and((root, cq, cb) -> cb.equal(root.get("provider").get("id"), providerId));
        boolean showActive = active == null || active;
        spec = spec.and((root, cq, cb) -> cb.equal(root.get("active"), showActive));
        return services.findAll(spec, pageable).map(ServiceResponse::from);
    }

    private BusinessService require(Long id) {
        return services.findById(id).orElseThrow(() -> new NotFoundException("Service not found"));
    }

    private UserAccount provider(Authentication a) {
        UserAccount u = current.require(a);
        if (u.getRole() != Role.PROVIDER)
            throw new ForbiddenException("Only providers can manage services");
        return u;
    }

    private void own(BusinessService s, UserAccount p) {
        if (!s.getProvider().getId().equals(p.getId()))
            throw new ForbiddenException("You do not own this service");
    }
}
