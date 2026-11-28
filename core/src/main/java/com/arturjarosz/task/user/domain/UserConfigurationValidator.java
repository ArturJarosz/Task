package com.arturjarosz.task.user.domain;

import com.arturjarosz.task.sharedkernel.exceptions.ExceptionCodes;
import com.arturjarosz.task.user.model.FontSize;
import com.arturjarosz.task.user.model.ThemeMode;
import com.arturjarosz.task.user.model.UserConfigurationName;

import java.util.Arrays;

import static com.arturjarosz.task.sharedkernel.exceptions.BaseValidator.assertIsTrue;
import static com.arturjarosz.task.sharedkernel.exceptions.BaseValidator.assertNotNull;
import static com.arturjarosz.task.sharedkernel.exceptions.BaseValidator.createMessageCode;

/**
 * Checks values of user configurations; a new {@link UserConfigurationName} needs its own case here.
 */
public final class UserConfigurationValidator {

    // The frontend owns the layout format, so only its size is checked here
    static final int MAX_DASHBOARD_LAYOUT_LENGTH = 4000;

    private UserConfigurationValidator() {
        throw new IllegalStateException(ExceptionCodes.NOT_FOR_INSTANTIATING);
    }

    public static void validateConfiguration(UserConfigurationName name, String value) {
        assertNotNull(name, createMessageCode(ExceptionCodes.NULL, UserExceptionCodes.USER,
                UserExceptionCodes.CONFIGURATION, UserExceptionCodes.NAME));
        assertNotNull(value, createMessageCode(ExceptionCodes.NULL, UserExceptionCodes.USER,
                UserExceptionCodes.CONFIGURATION, UserExceptionCodes.VALUE));
        switch (name) {
            case THEME_MODE -> assertIsTrue(isEnumValue(value, ThemeMode.class),
                    createMessageCode(ExceptionCodes.NOT_VALID, UserExceptionCodes.USER,
                            UserExceptionCodes.CONFIGURATION, UserExceptionCodes.THEME_MODE), value);
            case FONT_SIZE -> assertIsTrue(isEnumValue(value, FontSize.class),
                    createMessageCode(ExceptionCodes.NOT_VALID, UserExceptionCodes.USER,
                            UserExceptionCodes.CONFIGURATION, UserExceptionCodes.FONT_SIZE), value);
            case DASHBOARD_LAYOUT -> assertIsTrue(!value.isBlank() && value.length() <= MAX_DASHBOARD_LAYOUT_LENGTH,
                    createMessageCode(ExceptionCodes.NOT_VALID, UserExceptionCodes.USER,
                            UserExceptionCodes.CONFIGURATION, UserExceptionCodes.DASHBOARD_LAYOUT),
                    String.valueOf(MAX_DASHBOARD_LAYOUT_LENGTH));
        }
    }

    private static <E extends Enum<E>> boolean isEnumValue(String value, Class<E> enumClass) {
        return Arrays.stream(enumClass.getEnumConstants()).anyMatch(constant -> constant.name().equals(value));
    }
}
