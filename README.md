# Boolean-Expression-Simplifier
This program is designed to take a boolean expression and simplify it as much as possible, using the rules of boolean algebra. 

Boolean Simplifier User Manual / ReadMe
This program implements a Boolean algebra expression parser and simplifier based on abstract syntax trees (ASTs) and standard Boolean algebra rules.
1. Syntax and Input Format
The program accepts a single line of input representing a Boolean expression. The expression must strictly adhere to the following syntax rules:
A. Operators
Concept
Symbol
Description
OR (Sum)
+
Explicit OR operation.
AND (Product)
Implicit
Concatenation of terms (e.g., AB means A * B).
AND (Product)
*
Explicit AND operation (Recommended for clarity).
NOT (Complement)
'
Must be a single ASCII apostrophe (e.g., A', (AB)').

B. Variables and Constants
Concept
Symbol
Description
Variables
A to Z
Must be single uppercase English letters (A, B, C, etc.).
Constant 1 (True)
1
Represents the constant Boolean value True.
Constant 0 (False)
0
Represents the constant Boolean value False.


C. Precedence (High to Low)
The parser follows standard Boolean algebra precedence:
Parentheses ( )
NOT '
AND (Implicit AB or explicit *)
OR +
2. Program Execution and Output
A. Execution Steps
The program prompts the user: Enter Boolean expression:
The user enters the expression and presses Enter.
The program first displays the parsed expression (the AST printed as a string).
The program then iteratively applies simplification rules and prints a trace of each rule application.
B. Trace Output Format
The simplification process provides a step-by-step trace using the following structure:
Step 1
Before: (A + A')
Rule: Complement Rule (A + A' = 1)
After: 1
where: (A + A')

C. Final Output
The final result is printed once the expression reaches a fixed point (no further rules can be applied).
Parsed:       ...
Simplified:   ... (the final, simplified expression)

3. Limitations and Caveats

A. Variable Format
Single-Character Variables Only: The parser only supports single uppercase letters (A through Z) as variables. Multi-letter variable names are not supported (e.g., TEMP, INPUT).
B. NOT Symbol
The NOT symbol must be the ASCII apostrophe ('). Using other similar characters (like the prime symbol ′ or exclamation mark !) will result in a syntax error or unexpected behavior.
C. Order of Simplification
The program applies a recursive simplification strategy, meaning it attempts to simplify child nodes before applying rules to the parent node.
Commutative and Associative reordering is applied first to normalize the expression (e.g., sorting terms B+A to A+B) to ensure consistent pattern matching for rules like Idempotence.

