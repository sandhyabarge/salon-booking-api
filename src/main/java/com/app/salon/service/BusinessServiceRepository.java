package com.app.salon.service;

import org.springframework.data.jpa.repository.*;

public interface BusinessServiceRepository
        extends JpaRepository<BusinessService, Long>, JpaSpecificationExecutor<BusinessService> {}
