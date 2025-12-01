import java.util.*;

/**
 * CSC 204 – Boolean Simplifier Starter Program
**/

public class BooleanStarter {

   // ======== AST NODES ========
   interface Node {}

   static class Var implements Node, Comparable<Var> {
      String name;
      Var(String n) { name = n; }
      public String toString() { 
         return name; }
       
       //compares two variables and checks if they are equal
      @Override
        public boolean equals(Object o) {
            // exact same in memory
         if (this == o) 
            return true;
            
         //both must be variables to be equal
         if (o == null || getClass() != o.getClass()) 
            return false;
            
         //cast to variable to compare
         Var otherVar = (Var) o;
         // string comparison
         return name.equals(otherVar.name);
      }
      
      @Override
      public int hashCode() {
      // Uses Objects.hash to generate a hash code based on the unique name
         return Objects.hash(name); 
      }
      
      //compare Vars alphabetically by name
      @Override
      public int compareTo(Var otherVar) {
         return name.compareTo(otherVar.name);
      }
   
   
   }

   static class Const implements Node {
      boolean value;
      Const(boolean v) { value = v; }
      public String toString() { 
         return value ? "1" : "0"; }
   }

   static class Not implements Node {
      Node x;
      Not(Node x) { this.x = x; }
      public String toString() {
         boolean simple = (x instanceof Var) || (x instanceof Const);
         return (simple ? x.toString() : "(" + x + ")") + "'";
      }
      
    
      @Override
      public boolean equals(Object o) {
         if (this == o) 
            return true;
         if (o == null || getClass() != o.getClass()) 
            return false;
         Not otherNot = (Not) o;
      // Equality depends on the inner node being equal
         return x.equals(otherNot.x); 
      }
   
   
      @Override
      public int hashCode() {
      // Hash code depends on the inner node's hash code
         return Objects.hash(x); 
      }
   }

   static class And implements Node {
      Node left, right;
      And(Node l, Node r) { left = l; right = r; }
      public String toString() {
         return left.toString() + "" + right.toString(); // implicit AND
      }
   }

   static class Or implements Node {
      Node left, right;
      Or(Node l, Node r) { left = l; right = r; }
      public String toString() {
         return left.toString() + " + " + right.toString();
      }
   }



   // ======== SIMPLE PARSER (char[] based) ========
   static class Parser {
      char[] s;
      int i = 0;
   
      Parser(String input) {
      
         //check for ambiguous NOT symbols
         if (input.contains("~") || input.contains("!")) {
            throw new RuntimeException(
                    "Ambiguous NOT symbol; use apostrophe (') for complement.");
         }
         s = input.replaceAll("\\s+", "").toCharArray();
      }
   
      boolean eof() { 
         return i >= s.length; }
      char peek() { 
         return s[i]; }
      char next() { 
         return s[i++]; }      
      Node parse() { 
         return expr(); }
   
      // expr := term ('+' term)*
      Node expr() {
         Node left = term();
         while (!eof() && peek() == '+') {
            next();
            Node right = term();
            left = new Or(left, right);
         }
         return left;
      }
   
   
      // term := factor ((' * ' | implicit) factor)*
      Node term() {
         Node left = factor();
        
         while (!eof()) {
            char lookahead = peek();
            boolean isImplicit = false;
           
           // Case 1: EXPLICIT AND - Check for '*'
            if (lookahead == '*') {
               next(); // Consume the '*'
            }
            // Case 2: IMPLICIT AND - Check if the next character starts a new factor
            else if (isVar(lookahead) || lookahead == '(' || lookahead == '0' || lookahead == '1') {
               isImplicit = true; // Set flag for implicit AND
            }
            // Case 3: No more factors in this term
            else {
               break; 
            }
           
           // If we didn't break (meaning we had '*' or an implicit factor), 
           // parse the next factor and combine it with AND.
            if (lookahead == '*' || isImplicit) {
               Node right = factor();
               left = new And(left, right);
            }
         }
         return left;
      }      
      // factor := base ('\'' )*
      Node factor() {
         Node b = base();
      
      // Apply all trailing complements to the result of base()
         while (!eof() && peek() == '\'') {
            next(); // Consume the '
            b = new Not(b);
         }
         return b;
      }      
      // base := VAR | 0 | 1 | '(' expr ')'
      Node base() {
         char c = peek();
      
         if (isVar(c)) {
            next();
            return new Var("" + c);
         }
      
         if (c == '0') { next(); 
            return new Const(false); }
         if (c == '1') { next(); 
            return new Const(true); }
      
         if (c == '(') {
            next();
            Node e = expr();
            if (peek() == ')') {
               next(); // expect ')'
               return e;
            } else {
                    // SYNTAX ERROR
               throw new RuntimeException("Cannot simplify - invalid syntax near token ')' at position " + (i) + ".");
            }
         }
      
         throw new RuntimeException("Unexpected: " + c);
      }
   
      boolean isVar(char c) {
         return c >= 'A' && c <= 'Z';
      }
   }


   //count how many steps were needed to simplify.
   static int steps = 0;

   //method to trace the rules used
   static void printTrace(String before, String ruleIdName, String after, String where) {
      System.out.println("Step " + ++steps + "\nBefore: " + before + "\nRule: " +
         ruleIdName + "\nAfter: " + after + "\nwhere: " + where + "\n");
   }
   
   /*method to collect all the and nodes into a set, so their negations
   can be found, and the expressions can be simplfied (only for and terms)*/
   private static Set<Node> getAndLeaves(Node n) {
      Set<Node> leaves = new HashSet<>();
      if (n instanceof And) {
        // recursively add leaves from both sides of the and
         leaves.addAll(getAndLeaves(((And) n).left));
         leaves.addAll(getAndLeaves(((And) n).right));
      } else if (n instanceof Var || (n instanceof Not && ((Not)n).x instanceof Var)) {
        // Only collect fundamental terms (variables and single complements of variables)
         leaves.add(n);
      }
      return leaves;
   } 
   
   //check if a simple AND product of two terms contains a specific node (e.g., X or X').
   private static boolean productContains(And n, Node target) {
      return n.left.equals(target) || n.right.equals(target);
   }  
   
    // method to count the total number of terms in an OR chain before changing to a set
   private static int countOriginalTerms(Node n) {
      if (n instanceof Or) {
         return countOriginalTerms(((Or) n).left) + countOriginalTerms(((Or) n).right);
      }
      return 1;
   }

// method to rebuild an OR chain from a set of unique terms
   private static Node rebuildOr(Set<Node> terms) {
      Node rebuilt = null;
      for (Node term : terms) {
         if (rebuilt == null) {
            rebuilt = term;
         } else {
            rebuilt = new Or(rebuilt, term);
         }
      }
    // Return a Const(false) if the set was somehow empty (safety net)
      return rebuilt != null ? rebuilt : new Const(false); 
   }
   
   //method to collect all Or terms in a set, similar to the and method
   private static Set<Node> collectOrTerms(Node n, Set<Node> terms) {
      if (n instanceof Or) {
        // Recursively add terms from both sides of the OR
         collectOrTerms(((Or) n).left, terms);
         collectOrTerms(((Or) n).right, terms);
      } else {
        //simplify the term before adding it to ensure the code works for all rules
         Node simplifiedTerm = simplify(n); 
         terms.add(simplifiedTerm);
      }
      return terms;
   }    
  
  // ======== COMPARATOR ========
   static class NodeComparator implements java.util.Comparator<Node> {
      @Override
      public int compare(Node n1, Node n2) {
         // Define a priority order: Const (0, 1) < Var < Not < And < Or
         int typeOrder1 = getTypeOrder(n1);
         int typeOrder2 = getTypeOrder(n2);
         
         if (typeOrder1 != typeOrder2) {
            return typeOrder1 - typeOrder2;
         }
         
         // If types are the same, compare based on their content
         if (n1 instanceof Const) {
            return Boolean.compare(((Const) n1).value, ((Const) n2).value); // 0 before 1
         } else if (n1 instanceof Var) {
            return ((Var) n1).compareTo((Var) n2); // A before B
         } else if (n1 instanceof Not) {
            // Compare the inner node (e.g., A' before B')
            return compare(((Not) n1).x, ((Not) n2).x);
         } else if (n1 instanceof And) {
            // Compare ANDs: first by left child, then by right child
            And a1 = (And) n1;
            And a2 = (And) n2;
            int leftComparison = compare(a1.left, a2.left);
            if (leftComparison != 0) {
               return leftComparison;
            }
            return compare(a1.right, a2.right);
         } else if (n1 instanceof Or) {
            // Compare ORs: first by left child, then by right child
            Or o1 = (Or) n1;
            Or o2 = (Or) n2;
            int leftComparison = compare(o1.left, o2.left);
            if (leftComparison != 0) {
               return leftComparison;
            }
            return compare(o1.right, o2.right);
         }
         
         // Should not happen for Var, Const, Not, And, Or
         return 0; 
      }
      
      // Helper to assign a numerical order to node types
      private int getTypeOrder(Node n) {
         if (n instanceof Const) 
            return 1;
         if (n instanceof Var) 
            return 2;
         if (n instanceof Not) 
            return 3;
         if (n instanceof And) 
            return 4;
         if (n instanceof Or) 
            return 5;
         return 99; // Fallback
      }
   }
   
   // ======== REORDERER ========
   
   // Method to reorder terms within an AND or OR expression
   static Node reorder(Node n) {
      if (n instanceof Or) {
         Set<Node> terms = new TreeSet<>(new NodeComparator());
         // Collect all OR terms into a sorted set
         collectOrTerms(n, terms); 
         
         // if collectOrTerms somehow returned an empty set, return the original node.
         if (terms.isEmpty()) { 
            return n; 
         }
         
         // Rebuild the OR chain from the sorted set
         Node rebuilt = rebuildOr(terms);
         
         return rebuilt;
         
         
      } else if (n instanceof And) {
         // Special handling for AND: We need to sort the leaves/terms of the product.
         Set<Node> leaves = new TreeSet<>(new NodeComparator());
         // Collect all AND leaves into a sorted set
         leaves.addAll(getAndLeaves(n)); 
         
         if (leaves.isEmpty()) { 
            return n; 
         }
         
         Node rebuilt = null;
         for (Node leaf : leaves) {
            if (rebuilt == null) {
               rebuilt = leaf;
            } else {
               rebuilt = new And(rebuilt, leaf);
            }
         }
         
         return rebuilt;
      }
      // If it's a leaf (Var, Const, Not), return it unchanged
      return n;
   }
  
   // ======== SIMPLIFIER  ========
   static Node simplify(Node n) {
   
      if(n instanceof And) {
         //creates a current variable so we can manipulate the current and as needed
         And thisAnd = (And) n;
         //creates a variable so we can trace the rules used 
         String beforeString = n.toString();
      
         
         //simplify the left and right sides of this and
         Node simplifiedLeft = simplify(thisAnd.left);
         Node simplifiedRight = simplify(thisAnd.right);
              
         // if the recursive calls changed the children, create a new node
         if (simplifiedLeft != thisAnd.left || simplifiedRight != thisAnd.right) {
            thisAnd = new And(simplifiedLeft, simplifiedRight);
            // After re-creating the AND, immediately reorder its terms before continuing
            Node reorderedNode = reorder(thisAnd);
            if (reorderedNode != null) {
               if (!reorderedNode.equals(thisAnd)) {
                  printTrace(thisAnd.toString(), "Commutative/Associative Law (Reorder AND)", reorderedNode.toString(), thisAnd.toString());
                  return simplify(reorderedNode);
               }
            // Only cast and update if reorderedNode is non-null
               thisAnd = (And) reorderedNode; 
            }
         }  
                   
         //rule 3 - a * 0 = 0
         
         //if the value is a constant, and if that constant is 0
         if(simplifiedLeft instanceof Const && !((Const)simplifiedLeft).value){
            //trace the rule
            printTrace(beforeString, "Annulment Rule (A * 0 = 0)", "0",
               n.toString());
            //return the end result
            return simplify(new Const(false));
         }
         
         //apply rule 3 in reverse
         if(simplifiedRight instanceof Const && !((Const)simplifiedRight).value){
            //trace the rule
            printTrace(beforeString, "Annulment Rule (A * 0 = 0)", "0",
               n.toString());
            //return the end result
            return simplify(new Const(false));
         }
         
         //rule 4 - a * 1 = a
         
         //if the value is a constant, and if that constant is 1
         if(simplifiedLeft instanceof Const && ((Const)simplifiedLeft).value){
            //trace the rule
            printTrace(beforeString, "Identity Rule (A * 1 = A)", simplifiedRight.toString(),
               n.toString());
            //return the end result
            return simplify(simplifiedRight);
         }
         
         //do rule 4 in reverse
         if(simplifiedRight instanceof Const && ((Const)simplifiedRight).value){
            //trace the rule
            printTrace(beforeString, "Identity Rule (A * 1 = A)", simplifiedLeft.toString(),
               n.toString());
            //return the end result
            return simplify(simplifiedLeft);
         }
         
         //rule 7 - a * a = a
         
         //checks if the value of left and right are equal
         if(simplifiedLeft.equals(simplifiedRight)){
            //trace the rule
            printTrace(beforeString, "Idempotent Rule (A * A = A)", simplifiedRight.toString(),
               n.toString());
            //return the end result
            return simplify(simplifiedRight);
         }
         
         //rule 8 - a * !a = 0
         
         // If an and term contains a variable and its negation anywhere in the product the result is 0
         java.util.Set<Node> leaves = getAndLeaves(thisAnd);
         //flag to check if we found a complement
         boolean complementFound = false;
         for (Node leaf : leaves) {
            if (leaf instanceof Var) {
               Var v = (Var) leaf;
               // check if the set contains the complement of the variable v
               Not complementOfV = new Not(v); 
               if (leaves.contains(complementOfV)) {
                  complementFound = true;
                  break;
               }
            }
         }
      
         if (complementFound) {
            printTrace(beforeString, "Commutative Complement Rule - (A * B * A' = 0)", "0", 
               n.toString());
            return new Const(false); // Simplifies the entire AND chain to 0
         }            
         
         //rule 12:  (A + B)(A + C) = A + BC
         
         //check if both have the + operation
         if(simplifiedLeft instanceof Or && simplifiedRight instanceof Or){
            //check if the added terms have a common A in all cases
            Or leftOr = (Or) simplifiedLeft;
            Or rightOr = (Or) simplifiedRight;
         
            Node A = null; // The common term
            Node B = null; // Unique term from the left OR
            Node C = null; // Unique term from the right OR
         
         //identify a b and c
         
            if (leftOr.left.equals(rightOr.left)) { // Pattern 1: (A+B)(A+C)
               A = leftOr.left;
               B = leftOr.right;
               C = rightOr.right;
            } 
            else if (leftOr.left.equals(rightOr.right)) { // Pattern 2: (A+B)(C+A)
               A = leftOr.left;
               B = leftOr.right;
               C = rightOr.left;
            } 
            else if (leftOr.right.equals(rightOr.left)) { // Pattern 3: (B+A)(A+C)
               A = leftOr.right;
               B = leftOr.left;
               C = rightOr.right;
            } 
            else if (leftOr.right.equals(rightOr.right)) { // Pattern 4: (B+A)(C+A)
               A = leftOr.right;
               B = leftOr.left;
               C = rightOr.left;
            }
         
         // if common A is found, return the results 
            if (A != null) {
            
            // Result is A + (B AND C)
               Node andBC = new And(B, C);
               //trace the rule
               printTrace(beforeString, "Absorption Rule: (A + B)(A + C) = A + BC", 
                  A.toString() + andBC.toString(),n.toString());
            //return the end result
               return simplify(new Or(A,andBC));       
            }
            
         }
         
         // distributive law (A + B) * (C + D)
         if (simplifiedLeft instanceof Or && simplifiedRight instanceof Or) {
         
            Or leftOr = (Or) simplifiedLeft;
            Or rightOr = (Or) simplifiedRight;
         
            Node A = leftOr.left;
            Node B = leftOr.right; 
            Node C = rightOr.left;
            Node D = rightOr.right;
         
         // Result is AC + AD + BC + BD
         
         // Create the four AND terms
            Node termAC = new And(A, C);
            Node termAD = new And(A, D);
            Node termBC = new And(B, C);
            Node termBD = new And(B, D);
         
         // combine them with OR (termAC + (termAD + (termBC + termBD)))
            Node result = new Or(termAC, new Or(termAD, new Or(termBC, termBD)));
         
         //print trace
            printTrace(beforeString, "Distributive Law (Expansion)", result.toString(), n.toString());
         
         // return res
            return simplify(result); 
         }
      
         //returns the newly simplified sides if no rules are applied
         return n;
         
      }
      else if(n instanceof Not) {
         //creates a current variable so we can manipulate the current not as needed
         Not thisNot = (Not) n;
         //creates a variable so we can trace the rules used 
         String beforeString = n.toString();
         
         //rule 9 !(!A) = A
         
         //if the not leads to another not
         if(thisNot.x instanceof Not){
            // store the child into a new node
            Not doubleNot = (Not)thisNot.x;
         
         // Store the child's child (the inner expression X) into a new Node.
         // X can be a Var, And, Or, etc.
            Node endRes = doubleNot.x;
            //trace the rule
            printTrace(beforeString, "Double Negation Rule (A')'= A)", endRes.toString(),
               n.toString());
            return simplify(endRes);    
         }    
         
         //DeMorgan's Law - (AB)' = A' + B'
         //check for an and under the not
         if(thisNot.x instanceof And){
            //cast the term into two seperate terms
            Node primeA1 = new Not(((And)thisNot.x).left);
            Node primeB1 = new Not(((And)thisNot.x).right);
            
            //recursively simplify
            Node primeA2 = simplify(primeA1);
            Node primeB2 = simplify(primeB1);
           
            //trace the rule
            printTrace(beforeString, "DeMorgan's Law - (AB)' = A' + B'", primeA2.toString() + " + "+ 
               primeB2.toString(),n.toString());
         
            //return the result
            return simplify(new Or(primeA2,primeB2));
         }
         
         //DeMorgan's Law - (A + B)' = A'(B')
         //check for an and under the not
         if(thisNot.x instanceof Or){
            //cast the term into two seperate terms
            Node primeA1 = new Not(((Or)thisNot.x).left);
            Node primeB1 = new Not(((Or)thisNot.x).right);
            
            //recursively simplify
            Node primeA2 = simplify(primeA1);
            Node primeB2 = simplify(primeB1);
           
            //trace the rule
            printTrace(beforeString, "DeMorgan's Law - (A + B)' = A'(B')", primeA2.toString() + "("+ 
               primeB2.toString() + ")",n.toString());
         
            //return the result
            return simplify(new And(primeA2,primeB2));
         }       
      
      }
      
      else if(n instanceof Or) {
         //creates a current variable so we can manipulate the current or as needed
         Or thisOr = (Or) n;
         //creates a variable so we can trace the rules used 
         String beforeString = n.toString();
         
         //simplify the left and right sides of this or
         Node simplifiedLeft = simplify(thisOr.left);
         Node simplifiedRight = simplify(thisOr.right);
         
         // if the recursive calls changed the children, create a new node
         if (simplifiedLeft != thisOr.left || simplifiedRight != thisOr.right) {
            thisOr = new Or(simplifiedLeft, simplifiedRight);
            // After re-creating the OR, immediately reorder its terms before continuing
            Node reorderedNode = reorder(thisOr);
            if (reorderedNode != null) {
               if (!reorderedNode.equals(thisOr)) {
                  printTrace(thisOr.toString(), "Commutative/Associative Law (Reorder AND)", reorderedNode.toString(), thisOr.toString());
                  return simplify(reorderedNode);
               }
            // Only cast and update if reorderedNode is non-null
               thisOr = (Or) reorderedNode; 
            }
         } 
         
         Set<Node> terms = new HashSet<>();
      // the or becomes a set with no duplicates
         collectOrTerms(thisOr, terms);  
         
         //(A + 1 = 1)
      // If the constant '1' (Const(true)) is present, the entire expression is 1
         if (terms.contains(new Const(true))) {
            printTrace(beforeString, "Annulment Rule (A + 1 = 1)", "1", beforeString);
            return simplify(new Const(true));
         }
      
      // (A + A' = 1) 
      // Check if any term and its complement exist in the set
         for (Node T : terms) {
            Node complementT = null;
         
         // Simple Complement check (only for Vars and Not(Vars))
            if (T instanceof Var) {
               complementT = new Not(T); // Complement of A is A'
            } else if (T instanceof Not && ((Not)T).x instanceof Var) {
               complementT = ((Not) T).x; // Complement of A' is A
            }
         
         // Check if the determined complement exists in the set
            if (complementT != null && terms.contains(complementT)) {
            // We found a pair (like B and B')
               printTrace(beforeString, "Complement Rule (X + X' = 1)", "1", beforeString);
               return simplify(new Const(true)); // The entire expression is 1
            }
         }
                  
         //rule 5 A+A = A
      
      // if the number of unique terms is less than the original count, idempotency occurred
         if (terms.size() < countOriginalTerms(thisOr)) {
         
         // convert the simplified set back to a readable string for tracing
            String newTermsString = String.join(" + ", terms.stream().map(Node::toString).toArray(String[]::new));
         
            printTrace(beforeString, "Commutative Idempotency Law (A + A = A)", 
                   newTermsString, beforeString);
         
         // return result and resimplify 
            return simplify(simplify(rebuildOr(terms)));
         }
         
          //Factoring Law AB + AC = A(B+C)
         if(simplifiedLeft instanceof And && simplifiedRight instanceof And){
            //check if the multiplied terms have a common A in all cases
            And leftAnd = (And) simplifiedLeft;
            And rightAnd = (And) simplifiedRight;
         
            Node A = null; // The common term
            Node B = null; // Unique term from the left OR
            Node C = null; // Unique term from the right OR
         
         //identify a b and c
         
            if (leftAnd.left.equals(rightAnd.left)) { // Pattern 1: (AB)(AC)
               A = leftAnd.left;
               B = leftAnd.right;
               C = rightAnd.right;
            } 
            else if (leftAnd.left.equals(rightAnd.right)) { // Pattern 2: (AB)(CA)
               A = leftAnd.left;
               B = leftAnd.right;
               C = rightAnd.left;
            } 
            else if (leftAnd.right.equals(rightAnd.left)) { // Pattern 3: (BA)(AC)
               A = leftAnd.right;
               B = leftAnd.left;
               C = rightAnd.right;
            } 
            else if (leftAnd.right.equals(rightAnd.right)) { // Pattern 4: (BA)(CA)
               A = leftAnd.right;
               B = leftAnd.left;
               C = rightAnd.left;
            }
         
         // if common A is found, return the results 
            if (A != null) {
            
            // Result is A(B + C)
               Node orBC = new Or(B, C);
               //trace the rule
               printTrace(beforeString, "Factoring Law AB + AC = A(B+C)", 
                  A.toString() + "(" + orBC.toString() + ")",n.toString());
            //return the end result
               return simplify(new And(A,orBC));       
            }
         
         }
      
         
         //rule 1 - a + 0 = a
         
         //if the value is a constant, and if that constant is 0
         if(simplifiedLeft instanceof Const && !((Const)simplifiedLeft).value){
            //trace the rule
            printTrace(beforeString, "Identity Rule (A + 0 = A)", simplifiedRight.toString(),
               n.toString());
            //return the end result
            return simplify(simplifiedRight);
         }
         
         //apply the same rule in reverse  - 0 + a = 0
         if(simplifiedRight instanceof Const && !((Const)simplifiedRight).value){
            //trace the rule
            printTrace(beforeString, "Identity Rule (A + 0 = A)", simplifiedLeft.toString(),
               n.toString());
            //return the end result
            return simplify(simplifiedLeft);
         }
         
         //rule 2 - a + 1 = 1
         
         //if the value is a constant, and if that constant is 1
         if(simplifiedLeft instanceof Const && ((Const)simplifiedLeft).value){
            //trace the rule
            printTrace(beforeString, "Annulment Rule (A + 1 = 1)", "1",
               n.toString());
            //return the end result
            return simplify(new Const(true));
         }
         
         //do the same thing in reverse
         if(simplifiedRight instanceof Const && ((Const)simplifiedRight).value){
            //trace the rule
            printTrace(beforeString, "Annulment Rule (A + 1 = 1)", "1",
               n.toString());
            //return the end result
            return simplify(new Const(true));
         }
                     
         //rule 6 A+!A = 1
         
         //if the value of the left and the right are equal to eachother, and one is NOT
         if(simplifiedLeft instanceof Not && ((Not)simplifiedLeft).x.equals(simplifiedRight)){
            //trace the rule
            printTrace(beforeString, "Complement Rule (A + A' = 1)", "1",
               n.toString());
            //return the end result
            return simplify(new Const(true));
         }
         
         //apply rule 6 in reverse
         if(simplifiedRight instanceof Not && ((Not)simplifiedRight).x.equals(simplifiedLeft)){
            //trace the rule
            printTrace(beforeString, "Complement Rule (A + A' = 1)", "1",
               n.toString());
            //return the end result
            return simplify(new Const(true));
         }
         
         //rule 10 - A + AB = A 
         
         if (simplifiedRight instanceof And) {
            Node target = simplifiedLeft;
            And product = (And) simplifiedRight;
         
            boolean containsTarget = false;
         
         //cCheck the two direct children
            if (target.equals(product.left) || target.equals(product.right)) {
               containsTarget = true;
            }
         
         //if not found, check one level deeper in the left sub-tree
            if (!containsTarget && product.left instanceof And) {
               And nestedLeft = (And) product.left;
            // Check grandchildren
               if (target.equals(nestedLeft.left) || target.equals(nestedLeft.right)) {
                  containsTarget = true;
               }
            }
         
         // If not found, check one level deeper in the right sub-tree
            if (!containsTarget && product.right instanceof And) {
               And nestedRight = (And) product.right;
            // check grandchildren
               if (target.equals(nestedRight.left) || target.equals(nestedRight.right)) {
                  containsTarget = true;
               }
            }
         
            if (containsTarget) {
            //trace the rule
               printTrace(beforeString, "Absorption Law (A + AB = A)", simplifiedLeft.toString(),
                  n.toString());
            //return the end result
               return simplify(simplifiedLeft);
            }
         }
      
      //reverse rule 10 - AB + A = A 
         if (simplifiedLeft instanceof And) {
            Node target = simplifiedRight;
            And product = (And) simplifiedLeft;
         
            boolean containsTarget = false;
         
         //Check the two direct children
            if (target.equals(product.left) || target.equals(product.right)) {
               containsTarget = true;
            }
         
         //If not found, check one level deeper in the left sub-tree.
            if (!containsTarget && product.left instanceof And) {
               And nestedLeft = (And) product.left;
            // Check grandchildren
               if (target.equals(nestedLeft.left) || target.equals(nestedLeft.right)) {
                  containsTarget = true;
               }
            }
         
         //If not found, check one level deeper in the right sub-tree
            if (!containsTarget && product.right instanceof And) {
               And nestedRight = (And) product.right;
            // Check grandchildren
               if (target.equals(nestedRight.left) || target.equals(nestedRight.right)) {
                  containsTarget = true;
               }
            }
         
            if (containsTarget) {
            //trace the rule
               printTrace(beforeString, "Absorption Law (AB + A = A)", simplifiedRight.toString(),
                  n.toString());
            //return the end result
               return simplify(simplifiedRight);
            }
         }      
               
         //rule 11 - A + A'B = A + B
      
         Set<Node> originalTerms = new HashSet<>(terms);
         boolean changed = false;
      
      // Iterate over all terms to find potential X or X' terms.
         for (Node term1 : originalTerms) {
            if (changed) 
               break; 
         
         // Check if term1 is a simple variable or its negation
            if (!(term1 instanceof Var || (term1 instanceof Not && ((Not)term1).x instanceof Var))) {
               continue;
            }
         
            Node A = (term1 instanceof Var) ? term1 : ((Not)term1).x;
            Node Aprime = (term1 instanceof Not) ? term1 : new Not(A);
         
         // iterate over the rest of the terms looking for the product A'B or AB
            for (Node term2 : originalTerms) {
               if (term1.equals(term2) || !(term2 instanceof And)) 
                  continue;
            
               And product = (And) term2;
            
            // case A + A'B = A + B 
            // Check if the product (term2) contains A'
               if (terms.contains(A) && productContains(product, Aprime)) {
               
               // Find B
                  Node B = product.left.equals(Aprime) ? product.right : product.left;
               
               // Apply rule by removing X'Y and adding Y
                  terms.remove(product);
                  terms.add(B);          
               
                  printTrace(beforeString, "Absorption Law (A + A'B = A + B)", 
                       A.toString() + " + " + B.toString(), beforeString);
                  changed = true;
                  break;
               }
               
               // case A' + AB = A' + B
               // Check if the product (term2) contains A
               else if (terms.contains(Aprime) && productContains(product, A)) {
               
               // find B
                  Node B = product.left.equals(A) ? product.right : product.left;
               
               //apply rule by removing AB and adding B
                  terms.remove(product);
                  terms.add(B);       
               
                  printTrace(beforeString, "Absorption Law (A' + AB = A' + B)", 
                       Aprime.toString() + " + " + B.toString(), beforeString);
                  changed = true;
                  break;
               }
            }
         }
      
      
      // If the set of terms changed, rebuild the AST from the simplified set and simplify again.
         if (changed) {
            Node rebuilt = null;
            for (Node term : terms) {
               if (rebuilt == null) {
                  rebuilt = term;
               } else {
                  rebuilt = new Or(rebuilt, term);
               }
            }
         // Recursively simplifyT
            return simplify(rebuilt);
         }
         
         
         //returns the newly simplified sides if no rules are applied
         return n;
      
      }
      return n;
   }



   // ======== DRIVER ========
   public static void main(String[] args) {
      Scanner in = new Scanner(System.in);
   
      System.out.print("Enter Boolean expression: ");
      String expr = in.nextLine();
   
      Parser p = new Parser(expr);
      Node root = p.parse();
   
      System.out.println("Parsed:       " + root);
      Node simplified = simplify(root);
      if(steps == 0){
         System.out.println("No further simplification - reached fixed point.");
      }
      System.out.println("Simplified:   " + simplified);
   
   }
}
