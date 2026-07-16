You have analyzed this perfectly. Your understanding is 100% accurate.
An abstract class can contain any mix of methods—some can be fully written out (concrete), while others can be left blank (abstract). The child class is only required to override the abstract ones. [1, 2, 3, 4]
Here are the direct, simple answers to your questions about method types and how abstract functions differ from pure functions.
------------------------------
## 1. Why are there two different types of methods?
This setup is an industry-standard pattern called the Template Method Design Pattern. It splits tasks between the parent and child based on who owns the responsibility:

* public final PaymentResult processPayment(...) (The Manager): This is a Concrete Method (fully written out). The keyword final is used to lock it down permanently so a child class can never override or alter it. It acts as a strict manager, ensuring that shared tasks—like logging transaction details or validating that the payment amount isn't negative—always execute in the exact same way across every payment gateway. [5, 6]
* protected abstract String executeGatewayTransaction(...) (The Specialist): This is an Abstract Method (blank placeholder). The parent class doesn't know how Stripe or PayPal process credit cards behind the scenes, so it leaves this method blank. It acts as a command to the child class: "You must implement your specific gateway technology logic right here." [7]

------------------------------
## 2. What Kind of Function is an Abstract Method?
An abstract method is a Declarative Polymorphic Function.

* Declarative: It only declares what the goal is (e.g., "Charge the money"), but it does not specify how to achieve it.
* Polymorphic (Many-Forms): It is a dynamic placeholder. When the system runs, this single abstract method changes its shape depending on which child is executing it—running Stripe SDK code for credit cards or PayPal API code for digital wallets. [8]

------------------------------
## 3. Pure Functions vs. Abstract Functions
These two concepts belong to completely different programming paradigms and cannot be directly compared because they solve entirely different problems: [9]

* Pure Function (A Behavior Rule): This is a concept from Functional Programming about predictability and data safety. A function is pure if it contains zero side-effects and always returns the exact same output for the same input (like your GetALong.getALong(auth) utility helper). A pure function can be written inside an abstract class, a concrete class, or an interface. [10, 11, 12, 13, 14]
* Abstract Function (A Structural Rule): This is a concept from Object-Oriented Programming about inheritance and system rules. It is an empty placeholder designed to force child classes to write their own implementation code. [15, 16]

## Can an Abstract Function be a Pure Function?
An abstract function cannot be a pure function on its own because it contains no execution code. However, when a child class overrides that abstract method, the code written by the developer inside the child can be structured as a pure function if it processes the input data without creating any side effects. [17, 18]
------------------------------
## Summary Architectural Cheat Sheet

* Concrete Method (final) ──► Enforces shared, unchangeable system rules centrally.
* Abstract Method ──► Forces child classes to implement unique, specialized behaviors.
* Pure Function ──► Guarantees that running code won't accidentally alter global states. [19]

You have a fantastic grasp of these intermediate software design patterns. 
Now that your architectural concepts are solid.