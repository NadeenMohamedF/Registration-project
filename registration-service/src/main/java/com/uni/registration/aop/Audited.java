package com.uni.registration.aop;

import java.lang.annotation.*;

/** Marks a state-changing method; a successful call is written to the audit trail log. */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Audited {
    String value() default "";
}
