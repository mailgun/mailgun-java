package com.mailgun.util;

import lombok.experimental.UtilityClass;

@UtilityClass
public class EmailUtil {

    /**
     * <p>
     * Method concatenates the username and email address of the user.
     * </p>
     *
     * @param name username
     * @param email email address of the user
     * @return concatenated result
     */
    public static String nameWithEmail(String name, String email) {
        return StringUtil.isBlank(name) ? email : name + " <" + email + ">";
    }

}
