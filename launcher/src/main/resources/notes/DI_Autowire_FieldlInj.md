# Autowire: Field Injection | Constructor Injection

## 1. Why We Avoid @Autowired on Private Fields
Using @Autowired directly on private fields is known as Field Injection. While it requires less typing, it is considered an anti-pattern in modern enterprise Java development for several major reasons: [1, 2]

* Hidden Dependencies: It hides what a class actually needs to run. If a class has 10 private fields annotated with @Autowired, you can still instantiate it with a simple new MyService(), but it will instantly throw a NullPointerException at runtime because Spring wasn't there to inject the fields behind the scenes. [3, 4]
* Impossible to Unit Test: Field injection tightly couples your code to the Spring Container. If you want to write a fast JUnit test without starting up the entire Spring database context, you cannot easily pass mocked repositories into private fields unless you resort to slow, messy reflection tools (like ReflectionTestUtils). With constructor injection, you can pass mocks directly into new MyService(mockRepo). [5, 6, 7, 8]
* Breaks Immutability (final): You cannot mark field-injected properties as final. This means the fields can accidentally be reassigned or modified anywhere else inside your service code after initialization, breaking thread-safety rules. [9, 10, 11]

------------------------------
## 2. When Should You Use @Autowired Over Constructor Injection?
In a clean production architecture, Constructor Injection should be used 95% of the time. However, there are a few specific exceptions where using @Autowired is necessary or preferred: [12]

* Inside Configuration Classes: When you are building beans manually inside a @Configuration file, using @Autowired on setter methods or bean method arguments helps resolve complex circular lookups.
* Writing Integration Tests: Inside your src/test/java files (like a @SpringBootTest), you aren't writing production-ready immutable code. Using field-level @Autowired on your test fields is perfectly standard practice here to inject service components quickly. [13, 14]
* Resolving Complex Circular Dependencies (Edge Case): If two legacy services must absolutely call each other, a constructor setup will cause Spring to crash on boot. Using @Autowired on a Setter Method combined with the @Lazy annotation allows Spring to boot the classes first and wire the dependencies later. [15]

------------------------------
## 3. What About @RequiredArgsConstructor? (When and How)
Writing long constructors with 5 or 6 repository assignments manually introduces a lot of boilerplate noise. To eliminate this clutter completely while keeping the security benefits of constructor injection, the industry-standard choice is Lombok's @RequiredArgsConstructor. [16, 17]
## How It Works:
When you place @RequiredArgsConstructor at the top of a class, Lombok scans your file and automatically generates a hidden compiler constructor containing every field marked as final (or @NonNull). [18, 19, 20, 21]
Here is how your UserServiceImpl looks when rewritten to use this pattern:

package com.febin.ecomm.user.serviceImpl;
import com.febin.ecomm.auth.repository.UserAuthRepository;import com.febin.ecomm.user.repository.UserRepository;import lombok.RequiredArgsConstructor; // 1. Import Lombok annotationimport org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor // 2. Tells Lombok to build the constructor automaticallypublic class UserServiceImpl implements UserService {

    // 3. Mark fields as 'final'. Lombok will ONLY include final fields in the constructor!
    private final UserRepository userRepository; 
    private final UserAuthRepository userAuthRepository; 

    // Look! No manual constructor written here. The file stays clean and readable.

    @Override
    public UserProfileUpdateResponse updateUser(Long userId, UserProfileUpdateRequest request) {
        // Both repositories are fully initialized and ready to use here safely!
        var profile = userRepository.findById(userId);
        return null;
    }
}

## Why Spring and Lombok make a perfect team here:
Since Spring Boot 4.3+, whenever a Java class contains only one single constructor, Spring automatically treats it as the injection target—you don't even need to type the @Autowired keyword anywhere on the constructor. [22, 23, 24, 25]
By marking your fields as final and adding @RequiredArgsConstructor, Lombok generates that single constructor behind the scenes during compilation. This guarantees perfect thread safety, full testability, and zero boilerplate code clutter. [26, 27, 28]
Take your time making adjustments to your codebase! Whenever your tweaks are complete and your application boots up cleanly, let me know which component we should tackle next:
