import java.util.*;

/**
 * CSC 204  Boolean Simplifier Starter Program
**/

public class BooleanStarterV2 {

   // ======== AST NODES ========
   interface Node {}

   static class Var implements Node {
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
   
   }

   static class Const implements Node {
      boolean value;
      Const(boolean v) { value = v; }
      public String toString() { 
         return value ? "1" : "0"; }
      
      @Override
      public boolean equals(Object o) {
         if (this == o) 
            return true;
         if (o == null || getClass() != o.getClass()) 
            return false;
         Const otherConst = (Const) o;
         // Two constants are equal if their boolean values are equal
         return value == otherConst.value; 
      }
      
      //Provides a consistent hash code based on the value
      @Override
      public int hashCode() {
         // Hash code based on the value (1 for true, 0 for false)
         return value ? 1 : 0;
      }
   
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
   
      // term := factor factor*   (implicit AND)
      Node term() {
         Node left = factor();
         while (!eof()) {
            char lookahead = peek();
            
            //check for explicit AND operator '*'
            if (lookahead == '*') {
               next(); // Consume the '*'
               Node right = factor();
               left = new And(left, right);
            }
            else if (isVar(lookahead) || lookahead=='(' || lookahead=='0' || lookahead=='1') {
               Node right = factor();
               left = new And(left, right);
            }
            else {
               break; 
            }
         }
         return left;
      }
   
      // factor := base ('\'' )*
      Node factor() {
         Node b = base();
         while (!eof() && peek()=='\'') {
            next();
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
   
   /**
 * Utility to check if all terms in subsetProduct are present in supersetProduct.
 * This is used for the Absorption Law check: A + AB = A (A is subset of AB).
 * This works by converting both products into their canonical, flattened lists of operands 
 * and checking for list containment.
 */
   private static boolean isSubsetOf(Node subsetProduct, Node supersetProduct) {
      if (!(subsetProduct instanceof And || subsetProduct instanceof Var || subsetProduct instanceof Not) ||
        !(supersetProduct instanceof And || supersetProduct instanceof Var || supersetProduct instanceof Not)) {
         return false; // Can only compare products/literals
      }
   
    // Get the canonical list of operands for the superset (e.g., [A, B, C] for ABC)
      List<Node> supersetOperands = new ArrayList<>();
    // Use the same logic as normalizeAND to get the flat list
      if (supersetProduct instanceof And) {
         collectAndOperands((And) supersetProduct, supersetOperands);
      } else {
         supersetOperands.add(supersetProduct);
      }
    
    // Get the canonical list of operands for the subset (e.g., [A] for A)
      List<Node> subsetOperands = new ArrayList<>();
      if (subsetProduct instanceof And) {
         collectAndOperands((And) subsetProduct, subsetOperands);
      } else {
         subsetOperands.add(subsetProduct);
      }
   
    // Check if the superset list contains all items in the subset list.
    // We use a temporary mutable list for the superset to track consumption.
      List<Node> mutableSuperset = new ArrayList<>(supersetOperands);
    
      for (Node subsetNode : subsetOperands) {
        // Try to find and remove the subsetNode from the mutableSuperset list.
        // This relies on the robust equals() method of your Nodes.
         if (!mutableSuperset.remove(subsetNode)) {
            return false; // Found an element in the subset that's not in the superset
         }
      }
      return true; // All subset elements were found in the superset.
   }

/**
 * Helper to recursively collect all operands in an AND chain.
 * Used by isSubsetOf and normalizeAND.
 */
   private static void collectAndOperands(Node n, List<Node> operands) {
      if (n instanceof And) {
         collectAndOperands(((And) n).left, operands);
         collectAndOperands(((And) n).right, operands);
      } else {
         operands.add(n);
      }
   }

/**
 * Helper to recursively collect all operands in an OR chain.
 * Used by normalizeOR.
 */
   private static void collectOrOperands(Node n, List<Node> operands) {
      if (n instanceof Or) {
         collectOrOperands(((Or) n).left, operands);
         collectOrOperands(((Or) n).right, operands);
      } else {
         operands.add(n);
      }
   }
   
   /**
 * Puts an AND node into canonical form: flattened, deduplicated, and sorted.
 * This resolves associativity (A(BC) = (AB)C) and commutative idempotency (AB * BA = AB).
 */
   private static Node normalizeAND(Node n) {
      if (!(n instanceof And)) {
        // Should only be called on And nodes, but return simplified node otherwise.
         return simplify(n); 
      }
      And currentAnd = (And) n;
    
    // 1. Collect and Simplify Operands (Flattens nested ANDs)
      List<Node> simplifiedOperands = new ArrayList<>();
      collectAndOperands(currentAnd, simplifiedOperands);
    
    // Recursively simplify each operand before sorting/deduplication
      for (int i = 0; i < simplifiedOperands.size(); i++) {
         simplifiedOperands.set(i, simplify(simplifiedOperands.get(i)));
      }
    
    // --- Pre-Rebuild Simplification Rules for AND ---
    // Check for Annulment (A * 0 = 0)
      if (simplifiedOperands.contains(new Const(false))) {
         return new Const(false);
      }
    // Check for Identity (A * 1 = A)
      simplifiedOperands.removeIf(op -> op.equals(new Const(true)));
   
    // 2. Deduplicate (Idempotency: A * A = A) and Sort
    // We use a Set to deduplicate, then move to a List for sorting.
      Set<Node> uniqueSet = new HashSet<>(simplifiedOperands);
      List<Node> uniqueOperands = new ArrayList<>(uniqueSet);
    
    // Sort the operands to ensure canonical form (relies on Node's hashCode/toString for comparison)
      uniqueOperands.sort(Comparator.comparing(Node::toString));
    
    // 3. Rebuild
      if (uniqueOperands.isEmpty()) {
         return new Const(true); // Empty product defaults to 1 (Identity)
      }
      if (uniqueOperands.size() == 1) {
         return uniqueOperands.get(0);
      }
   
    // Rebuild the canonical AND tree
      Node rebuilt = uniqueOperands.get(0);
      for (int i = 1; i < uniqueOperands.size(); i++) {
         rebuilt = new And(rebuilt, uniqueOperands.get(i));
      }
   
    // Since simplification may have occurred (0s, 1s, duplicates), simplify the result again.
      return rebuilt;
   }
   
/**
 * Puts an OR node into canonical form: flattened, deduplicated, sorted, and absorbed.
 * This resolves associativity, commutative idempotency, and the Absorption Law.
 */
   private static Node normalizeOR(Node n) {
      if (!(n instanceof Or)) {
         return simplify(n);
      }
      Or currentOr = (Or) n;
   
    // 1. Collect and Simplify Operands (Flattens nested ORs)
      List<Node> simplifiedOperands = new ArrayList<>();
      collectOrOperands(currentOr, simplifiedOperands);
    
    // Recursively simplify each operand before sorting/deduplication
      for (int i = 0; i < simplifiedOperands.size(); i++) {
         simplifiedOperands.set(i, simplify(simplifiedOperands.get(i)));
      }
   
    // --- Pre-Rebuild Simplification Rules for OR ---
    // Check for Annulment (A + 1 = 1)
      if (simplifiedOperands.contains(new Const(true))) {
         return new Const(true);
      }
    // Check for Identity (A + 0 = A)
      simplifiedOperands.removeIf(op -> op.equals(new Const(false)));
   
    // 2. Deduplicate (Idempotency: A + A = A)
      Set<Node> uniqueSet = new HashSet<>(simplifiedOperands);
      List<Node> uniqueOperands = new ArrayList<>(uniqueSet);
    
    // 3. Tautology Law (X + X' = 1) - NEW CHECK
      for (int i = 0; i < uniqueOperands.size(); i++) {
         Node term = uniqueOperands.get(i);
        
        // Find the complement of the current term
         Node complementTerm;
         if (term instanceof Not) {
            // If term is Not(X), complement is X
            complementTerm = ((Not) term).x;
         } else {
            // If term is X, complement is Not(X)
            complementTerm = new Not(term);
         }
        
        // Use the uniqueSet to quickly check if the complement exists
         if (uniqueSet.contains(complementTerm)) {
            // Found X and X' in the sum. Expression simplifies to 1.
            printTrace(currentOr.toString(), "Tautology Law (X + X' = 1)", "1", currentOr.toString());
            return new Const(true);
         }
      }
   
   
    // 4. Absorption Law (A + AB = A) using Subset Check
    // We must rebuild the unique list from the set again after Tautology check
    // to ensure we work on the latest simplified and unique list.
      uniqueOperands = new ArrayList<>(uniqueSet); 
    
    // Iterate backwards to safely remove terms that are absorbed by others.
      for (int i = uniqueOperands.size() - 1; i >= 0; i--) {
         Node termI = uniqueOperands.get(i);
         for (int j = 0; j < uniqueOperands.size(); j++) {
            if (i == j) 
               continue;
            Node termJ = uniqueOperands.get(j);
            
            // If TermJ (e.g., A) is a subset of TermI (e.g., AB), TermI (AB) is redundant.
            if (isSubsetOf(termJ, termI)) {
               uniqueOperands.remove(i);
               break; 
            }
         }
      }
    
    // 5. Sort
      uniqueOperands.sort(Comparator.comparing(Node::toString));
   
    // 6. Rebuild
      if (uniqueOperands.isEmpty()) {
         return new Const(false); // Empty sum defaults to 0 (Identity)
      }
      if (uniqueOperands.size() == 1) {
         return uniqueOperands.get(0);
      }
   
    // Rebuild the canonical OR tree
      Node rebuilt = uniqueOperands.get(0);
      for (int i = 1; i < uniqueOperands.size(); i++) {
         rebuilt = new Or(rebuilt, uniqueOperands.get(i));
      }
    
    // Trace the entire simplification (idempotency + absorption)
      printTrace(currentOr.toString(), "Normalization (Flattening, Idempotency, Absorption)", 
               rebuilt.toString(), currentOr.toString());
   
      return rebuilt;
   }    
     
   // ======== SIMPLIFIER  ========
   static Node simplify(Node n) {
   
      if(n instanceof And) {
         return normalizeAND(n);
      }
      else if(n instanceof Not) {
         //creates a current variable so we can manipulate the current not as needed
         Not thisNot = (Not) n;
         //creates a variable so we can trace the rules used 
         String beforeString = n.toString();
         
         //rule 9 !(!A) = A
         
         //if the not leads to another not
         if(thisNot.x instanceof Not){
            //store the child into a new node
            Not doubleNot = (Not)thisNot.x;
            //store the child's child(the variable) into a new node
            Var endRes = (Var)doubleNot.x;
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
         return normalizeOR(n);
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
