package com.armemius.labwork.exceptions.object;

import com.armemius.labwork.exceptions.LabworkException;

public class DuplicatePostalAddressException extends LabworkException {

    public DuplicatePostalAddressException(String message) {
        super(message);
    }

    public DuplicatePostalAddressException() {
        super("Organization with this postal address already exists");
    }
}
