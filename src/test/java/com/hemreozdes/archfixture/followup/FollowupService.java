package com.hemreozdes.archfixture.followup;

import com.hemreozdes.archfixture.customer.CustomerFacade;
import jakarta.persistence.ManyToOne;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;

/**
 * ÖZ-TEST FIXTURE'I. FollowupService İZİN VERİLEN bir bağımlılık içerir (followup → customer):
 * R1'in bunu ihlal saymaması gerekir. Kuralın "her şeyi yasaklayan" bir kural olmadığının kanıtı.
 */
public class FollowupService {
    CustomerFacade customer;
}

/** R3 ihlali: başka modüldeki türe JPA ilişkisi (yalnızca ID saklanmalı). */
class ActionEntity {
    @ManyToOne
    CustomerFacade customer;
}

/** R7 ihlali: zaman Clock'tan değil, makinenin saatinden okunuyor. */
class ClockViolator {
    Instant current() {
        return Instant.now();
    }
}

/** R8 ihlali: alan enjeksiyonu. */
class FieldInjected {
    @Autowired
    Object dependency;
}