# How To Get User Principle From Authentication Security Context Holder

The second approach is significantly better and is considered the industry best practice.

``` 
// First Method
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    CustomUserDetails userPrincipal = (CustomUserDetails) auth.getPrincipal(); 

// Second Method     
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails userPrincipal)) {
    throw new AccessDeniedException("Access Denied: Invalid or missing authentication session.");
}
```

## Why the Second Approach is Superior

* Prevents Runtime Crashes (NullPointerException): The first approach assumes that getAuthentication() will never be null. If an unauthenticated user or an anonymous request slips through your filter chain to this endpoint, the first code block will immediately crash your application with a NullPointerException. The second approach handles a null security context gracefully.

* Eliminates Type Casting Risks (ClassCastException): The first block uses a raw hard-cast: (CustomUserDetails) auth.getPrincipal(). If the principal object changes during a framework migration or an anonymous user session (where it becomes a plain String like "anonymousUser"), a hard cast will throw a ClassCastException and fail.

* Uses Modern Java Pattern Matching: The second approach leverages modern Java instanceof pattern matching. It validates the object type, safely rules out null variables, and automatically declares and initialises your typed userPrincipal variable in one safe step if the condition is met.

* Returns Actionable Error Messages: Instead of bubbling a cryptic runtime trace (500 Error) back to your users, this approach throws an explicit AccessDeniedException which is intercepted cleanly by your GlobalExceptionHandler to return a standardized 403 Forbidden response payload.

## When Can You Shorten It?
If your endpoint is wrapped tightly at the class or method level with @PreAuthorize("isAuthenticated()"), Spring Boot guarantees that a valid authentication session exists before the method even starts executing. Even in that case, using the second block is still preferred because it protects your code from accidental security configuration oversights down the line.
Now that your security pattern is optimized, what should we build next?


