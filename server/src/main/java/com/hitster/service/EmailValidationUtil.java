package com.hitster.service;

import org.apache.commons.validator.routines.EmailValidator;

import javax.naming.NamingException;
import javax.naming.directory.Attributes;
import javax.naming.directory.InitialDirContext;
import java.util.Hashtable;

/**
 * Utility class for rigorous email validation.
 * Goes beyond simple regex by performing a two-step verification:
 * 1. Standard syntax validation.
 * 2. DNS lookup to confirm the domain actually has mail servers configured.
 */
public class EmailValidationUtil {

    private static final EmailValidator validator = EmailValidator.getInstance();

    /**
     * Determines if an email address is valid and belongs to an active,
     * mail-capable domain.
     * 
     * @param email The email address provided by the user
     * @return true if the email is structurally valid AND the domain can receive
     *         mail
     */
    public static boolean isValidEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }

        email = email.trim();

        if (!validator.isValid(email)) {
            return false;
        }

        return hasMXRecord(email);
    }

    /**
     * Performs a DNS query to look for Mail Exchange (MX) records on the target
     * domain.
     * This prevents users from registering with structurally valid but completely
     * non-existent or inactive domains.
     * 
     * @param email The structurally valid email address to check
     * @return true if an MX record is found, false if the domain is dead or throws
     *         an error
     */
    private static boolean hasMXRecord(String email) {
        String domain = email.substring(email.indexOf("@") + 1).toLowerCase();

        try {
            Hashtable<String, String> env = new Hashtable<>();
            env.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");

            InitialDirContext ctx = new InitialDirContext(env);
            Attributes attrs = ctx.getAttributes(domain, new String[] { "MX" });

            return attrs != null && attrs.get("MX") != null;

        } catch (NamingException e) {
            return false;
        }
    }
}