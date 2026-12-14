package com.jobtrack.controllers;

import com.jobtrack.exceptions.RequeteInvalideException;
import java.util.Set;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Le paramètre « sort » vient du client : on n'accepte que des champs connus,
 * sinon Hibernate échoue (erreur 500) sur un champ inexistant.
 */
final class Tri {

    private Tri() {}

    static Pageable verifier(Pageable pageable, Set<String> champsAutorises) {
        for (Sort.Order ordre : pageable.getSort()) {
            if (!champsAutorises.contains(ordre.getProperty())) {
                throw new RequeteInvalideException("Tri impossible sur « " + ordre.getProperty()
                        + " ». Champs autorisés : " + String.join(", ", champsAutorises.stream().sorted().toList()) + ".");
            }
        }
        return pageable;
    }
}
