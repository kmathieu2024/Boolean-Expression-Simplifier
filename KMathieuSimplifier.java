import java.util.*;

/**
 * CSC 204 – Boolean Simplifier Starter Program
**/

public class KMathieuSimplifier {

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

   // Helper to assign a numerical order to node types
   private static int getTypeOrder(Node n) {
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

  // compares nodes to put them in order 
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
            return Boolean.compare(((Const) n1).value, ((Const) n2).value);
         } else if (n1 instanceof Var) {
            // Assuming Var implements Comparable or has a compareTo method
            return ((Var) n1).compareTo((Var) n2);
         } else if (n1 instanceof Not) {
            return compare(((Not) n1).x, ((Not) n2).x);
         } else if (n1 instanceof And) {
            List<Node> factors1 = KMathieuSimplifier.collectAndTerms(n1);
            List<Node> factors2 = KMathieuSimplifier.collectAndTerms(n2);
            
            // 1. Compare size
            if (factors1.size() != factors2.size()) {
               return factors1.size() - factors2.size();
            }
            
            // 2. Compare factors element by element
            for (int i = 0; i < factors1.size(); i++) {
               int factorComparison = compare(factors1.get(i), factors2.get(i));
               if (factorComparison != 0) {
                  return factorComparison;
               }
            }
            return 0; // The ANDs are equivalent
         } else if (n1 instanceof Or) {
            List<Node> terms1 = KMathieuSimplifier.collectOrTerms(n1);
            List<Node> terms2 = KMathieuSimplifier.collectOrTerms(n2);
            
            // 1. Compare size
            if (terms1.size() != terms2.size()) {
               return terms1.size() - terms2.size();
            }
            
            // 2. Compare terms element by element
            for (int i = 0; i < terms1.size(); i++) {
               int termComparison = compare(terms1.get(i), terms2.get(i));
               if (termComparison != 0) {
                  return termComparison;
               }
            }
            return 0; // The ORs are equivalent
         }
        
        // Fallback for unexpected Node types
         return 0; 
      }
   }             


   public static List<Node> collectAndTerms(Node n) {
      List<Node> terms = new ArrayList<>();
        // Calls the private recursive helper
      collectAndTermsRecursive(n, terms); 
        // Sort the collected terms using the static comparator for a canonical form
      terms.sort(new NodeComparator());
      return terms;
   }

   private static void collectAndTermsRecursive(Node n, List<Node> terms) {
      if (n instanceof And) {
         collectAndTermsRecursive(((And) n).left, terms);
         collectAndTermsRecursive(((And) n).right, terms);
      } else {
         terms.add(n);
      }
   }

    //Recursively flattens an OR expression into a sorted list of its terms.
   public static List<Node> collectOrTerms(Node n) {
      List<Node> terms = new ArrayList<>();
        // Calls the private recursive helper
      collectOrTermsRecursive(n, terms); 
        // Sort the collected terms using the static comparator for a canonical form
      terms.sort(new NodeComparator());
      return terms;
   }

   private static void collectOrTermsRecursive(Node n, List<Node> terms) {
      if (n instanceof Or) {
         collectOrTermsRecursive(((Or) n).left, terms);
         collectOrTermsRecursive(((Or) n).right, terms);
      } else {
         terms.add(n);
      }
   }

   public static Node reorder(Node n) {
      if (n instanceof Var || n instanceof Const || n instanceof Not) {
        // Variables, Constants, and NOTs are already in canonical form (no reordering needed)
         return n;
      } 
   
      if (n instanceof And) {
        // 1. Flatten the entire AND expression into a sorted list of factors
         List<Node> factors = KMathieuSimplifier.collectAndTerms(n);
        
        // 2. Rebuild the AND node from the sorted list
         Node reorderedNode = factors.get(0);
         for (int i = 1; i < factors.size(); i++) {
            reorderedNode = new And(reorderedNode, factors.get(i));
         }
         return reorderedNode;
      
      } else if (n instanceof Or) {
        // 1. Flatten the entire OR expression into a sorted list of terms
         List<Node> terms = KMathieuSimplifier.collectOrTerms(n);
        
        // 2. Rebuild the OR node from the sorted list
         Node reorderedNode = terms.get(0);
         for (int i = 1; i < terms.size(); i++) {
            reorderedNode = new Or(reorderedNode, terms.get(i));
         }
         return reorderedNode;
      }
    
    // Should not happen, but return original node if type is unknown
      return n;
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
 
   public static boolean isFactorOf(Node factor, Node product) {
    //if the product isn't an AND, a factor only exists if they are equal (A is a factor of A)
      if (!(product instanceof And)) {
         return factor.equals(product); 
      }
   
    //flatten the factors of the potential product (AB)
      List<Node> productFactorsList = collectAndTerms(product);
      Set<Node> productFactors = new HashSet<>(productFactorsList); 
   
    // 3. Flatten the factors of the potential absorber (A)
      List<Node> factorFactorsList;
      if (factor instanceof And) {
         factorFactorsList = collectAndTerms(factor); 
      } else {
        // If the factor is a single literal (Var or Not), treat it as a list of one item
         factorFactorsList = List.of(factor); 
      }
   
    // subset Check
      for (Node f : factorFactorsList) {
         if (!productFactors.contains(f)) {
            // Found a factor of A that is NOT in AB.
            return false;
         }
      }
   
    // If the loop completes, all factors of A were found in AB
      return true;
   }      
        
   public static boolean isComplement(Node a, Node b) {
    // Case 1: a = A' and b = A
      if (a instanceof Not && ((Not)a).x.equals(b)) {
         return true;
      }
    // Case 2: a = A and b = A'
      if (b instanceof Not && ((Not)b).x.equals(a)) {
         return true;
      }
      return false;
   }

   public static Map<String, List<Node>> findFactors(Node t1, Node t2) {
    // Flatten both terms into their complete set of factors
      List<Node> factors1 = collectAndTerms(t1);
      List<Node> factors2 = collectAndTerms(t2);
   
      List<Node> common = new ArrayList<>();
      List<Node> unique1 = new ArrayList<>();
      List<Node> unique2 = new ArrayList<>();
   
    // Use a temporary list to track whats removed
      List<Node> tempFactors2 = new ArrayList<>(factors2);
   
    // Find common and unique factors for T1
      for (Node f1 : factors1) {
        // Check if f1 is present in factors2
         boolean found = false;
         for (int i = 0; i < tempFactors2.size(); i++) {
            if (f1.equals(tempFactors2.get(i))) {
               common.add(f1);
               tempFactors2.remove(i); // Remove the matched factor from the second list
               found = true;
               break;
            }
         }
         if (!found) {
            unique1.add(f1);
         }
      }
   
    // Any remaining factors in tempFactors2 are unique to T2
      unique2.addAll(tempFactors2);
   
    //results
      Map<String, List<Node>> result = new HashMap<>();
      result.put("common", common);
      result.put("unique1", unique1);
      result.put("unique2", unique2);
   
      return result;
   }

   public static Node rebuildAnd(List<Node> factors) {
      if (factors.isEmpty()) {
         return new Const(true); 
      }
   
    // Start with the first factor
      Node rebuilt = factors.get(0);
   
    // Combine the rest of the factors sequentially
      for (int i = 1; i < factors.size(); i++) {
         rebuilt = new And(rebuilt, factors.get(i));
      }
   
      return rebuilt;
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
      
         
              //distributive law A(B + C)
         if (simplifiedRight instanceof Or) {
         
            
            Or rightOr = (Or) simplifiedRight;
               
            Node A = simplifiedLeft;
            Node B = rightOr.left; 
            Node C = rightOr.right;
            
            // Result is AB + AC
            
            // Create the two AND terms
            Node termAB = new And(A, B);
            Node termAC = new And(A, C);
            
            // combine them with OR (termAC + termAB)
            Node result = new Or(termAB, termAC);
            
            //print trace
            printTrace(beforeString, "Distributive Law (Expansion)", result.toString(), n.toString());
            
            // return res
            return simplify(result); 
            
         }
         
         // distributive law (B + C)A
         if (simplifiedLeft instanceof Or) {
         
            
            Or leftOr = (Or) simplifiedLeft;
               
            Node A = simplifiedRight;
            Node B = leftOr.left; 
            Node C = leftOr.right;
            
            // Result is AB + AC
            
            // Create the two AND terms
            Node termAB = new And(A, B);
            Node termAC = new And(A, C);
            
            // combine them with OR (termAC + termAB)
            Node result = new Or(termAB, termAC);
            
            //print trace
            printTrace(beforeString, "Distributive Law (Expansion)", result.toString(), n.toString());
            
            // return res
            return simplify(result); 
            
         }
                    
         // if the recursive calls changed the children, create a new node
         if (simplifiedLeft != thisAnd.left || simplifiedRight != thisAnd.right) {
            thisAnd = new And(simplifiedLeft, simplifiedRight);
            // After re-creating the AND, immediately reorder its terms before continuing
            Node reorderedNode = reorder(thisAnd);
            if (reorderedNode != null) {
               if (!reorderedNode.equals(thisAnd)) {
                  printTrace(thisAnd.toString(), "Commutative Reorder", reorderedNode.toString(), thisAnd.toString());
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
                  
         //returns the newly simplified sides if no rules are applied
         return n;
         
      }
      else if(n instanceof Not) {
         Not thisNot = (Not) n;
         String beforeString = n.toString();
      
      // Rule 9: Double Negation (!(!A) = A)
         if(thisNot.x instanceof Not){
            Node endRes = ((Not)thisNot.x).x;
            printTrace(beforeString, "Double Negation Rule (A')'= A)", endRes.toString(), n.toString());
         // Always simplify the inner term X after removing the double negation
            return simplify(endRes); 
         }
      
      // DeMorgan's Law - (AB)' = A' + B'
         if(thisNot.x instanceof And){
            Node A = ((And)thisNot.x).left;
            Node B = ((And)thisNot.x).right;
         
         // create the new NOT terms
            Node primeA = new Not(A);
            Node primeB = new Not(B);
         
         //create the new OR node with the primed terms
            Node result = new Or(primeA, primeB);
         
         // Trace using the primed terms.
            printTrace(beforeString, "DeMorgan's Law - (AB)' = A' + B'", primeA.toString() + " + "+ primeB.toString(), n.toString());
         
         // Return the new OR node
            return simplify(result);
         }
      
      //DeMorgan's Law - (A + B)' = A'B'
         if(thisNot.x instanceof Or){
            Node A = ((Or)thisNot.x).left;
            Node B = ((Or)thisNot.x).right;
         
         // create the new NOT terms
            Node primeA = new Not(A);
            Node primeB = new Not(B);
         
         // Create the new AND node
            Node result = new And(primeA, primeB);
         
         // Trace
            printTrace(beforeString, "DeMorgan's Law - (A + B)' = A'(B')", primeA.toString() + "("+ primeB.toString() + ")", n.toString());
         
         // Return the new AND node
            return simplify(result);
         } 
      
      // If no DeMorgan's or Double Negation applied, return the node itself.
         return thisNot;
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
                  printTrace(thisOr.toString(), "Commutative/Associative Law (Reorder OR)", reorderedNode.toString(), thisOr.toString());
                  return simplify(reorderedNode);
               }
            // Only cast and update if reorderedNode is non-null
               thisOr = (Or) reorderedNode; 
            }
         } 
         
         Set<Node> terms = new HashSet<>();
      // the or becomes a set with no duplicates
         collectOrTerms(thisOr, terms);  
         
         boolean reduced = false;
         
         //factoring
         
         Set<Node> currentTerms = new HashSet<>(terms); // Use a copy of the set
         Set<Node> termsToCombine = new HashSet<>();
         boolean combined = false;
      
         for (Node T1 : currentTerms) {
            for (Node T2 : currentTerms) {
               if (T1.equals(T2) || termsToCombine.contains(T1) || termsToCombine.contains(T2)) {
                  continue;
               }
            
            //find the common factors
               Map<String, List<Node>> factors = findFactors(T1, T2); 
               List<Node> common = factors.get("common"); 
               List<Node> unique1 = factors.get("unique1"); 
               List<Node> unique2 = factors.get("unique2"); 
            
            /* only works if there are unique factors in both terms and these
            factors are a single complement pair (A and A')*/
               if (unique1.size() == 1 && unique2.size() == 1 && !common.isEmpty()) {
                  Node A1 = unique1.get(0);
                  Node A2 = unique2.get(0);
               
               // Check if A1 and A2 are complements
                  if (isComplement(A1, A2)) { 
                  // Rule applies: A'B + AB = B
                  
                  // Construct the simplified term 
                     Node B = rebuildAnd(common); 
                  
                  // Mark original terms for removal
                     termsToCombine.add(T1);
                     termsToCombine.add(T2);
                  
                  // Add the simplified termto the set
                     terms.add(B);
                     combined = true;
                  
                  // Trace
                     printTrace(T1.toString() + " + " + T2.toString(), 
                           "Complement Rule (AB + A'B = B)", B.toString(), n.toString());
                  
                  // Break inner loops after first successful combination
                     break; 
                  }
               }
            }
            if (combined) 
               break;
         }
      
         if (combined) {
            terms.removeAll(termsToCombine);
            Node rebuilt = rebuildOr(terms);
            return simplify(rebuilt);
         }
         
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
         
         // Absorption Law A + AB = A
         List<Node> currentTermsList = new ArrayList<>(terms); 
         Set<Node> absorbedTerms = new HashSet<>();
         boolean absorbedSomething = false;
      
      // Loop through every term as the potential absorber A
         for (Node A : currentTermsList) {
         // Loop through every other term as the potential absorbed product (AB)
            for (Node AB : currentTermsList) {
            
            // Skip comparing a term to itself, or if AB is already marked for removal
               if (A.equals(AB) || absorbedTerms.contains(AB)) {
                  continue;
               }
            
            // Check if A is a factor of AB
               if (isFactorOf(A, AB)) {
               // Found A + AB = A. The product term AB is redundant.
                  absorbedTerms.add(AB);
                  absorbedSomething = true;
               
               // NOTE: You can add tracing logic here
               }
            }
         }
      
         if (absorbedSomething) {
         // Remove all redundant terms from the main set
            terms.removeAll(absorbedTerms);
         
            printTrace(beforeString, "Absorption Law (A + AB = A)", terms.toString(), n.toString());
         
         // Rebuild the new OR node from the reduced set and call simplify on it.
            Node rebuilt = rebuildOr(terms);
            return simplify(rebuilt);
         }
                           
         //rule 11 - A + A'B = A + B
      
         Set<Node> originalTerms = new HashSet<>(terms);
         boolean changed = false;
      
      // Iterate over all terms to find potential A or A' terms.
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