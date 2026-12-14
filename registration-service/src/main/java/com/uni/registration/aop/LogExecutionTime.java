package com.uni.registration.aop;

import java.lang.annotation.*;

/** Marks a method whose execution time should be logged by {@link ServiceAspects#timing}. */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface LogExecutionTime { }
