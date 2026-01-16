import java.util.Scanner;

public class BooleanStarterV2A {

   interface Node {}

   static class Var implements Node {
      String name;
      Var(String n) { name = n; }
      public String toString() { 
         return name; }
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
   }

   static class And implements Node {
      Node left, right;
      And(Node l, Node r) { left = l; right = r; }
      public String toString() {
         return left.toString() + "" + right.toString();
      }
   }

   static class Or implements Node {
      Node left, right;
      Or(Node l, Node r) { left = l; right = r; }
      public String toString() {
         return left.toString() + " + " + right.toString();
      }
   }

   // -------- PARSER ----------
   static class Parser {
      char[] s;
      int i = 0;
   
      Parser(String input) {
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
   
      Node expr() {
         Node left = term();
         while (!eof() && peek() == '+') {
            next();
            Node right = term();
            left = new Or(left, right);
         }
         return left;
      }
   
      Node term() {
         Node left = factor();
         while (!eof() &&
              (isVar(peek()) || peek()=='(' || peek()=='0' || peek()=='1')) {
            Node right = factor();
            left = new And(left, right);
         }
         return left;
      }
   
      Node factor() {
         Node b = base();
         while (!eof() && peek()=='\'') {
            next();
            b = new Not(b);
         }
         return b;
      }
   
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
            next();
            return e;
         }
      
         throw new RuntimeException("Unexpected: " + c);
      }
   
      boolean isVar(char c) {
         return c >= 'A' && c <= 'Z';
      }
   }


   // ================================
   //         SIMPLIFIER
   // ================================

   static int step = 1;

   static void trace(String rule, Node before, Node after, String spot) {
      System.out.println(
         "Step " + (step++) + ": " +
         rule + " on " + spot +
         "     BEFORE: " + before +
         "     AFTER:  " + after);
   }

   static Node simplify(Node n) {
      boolean changed = true;
   
      while (changed) {
         step = 1;
         changed = false;
      
         Node[] result = applyAllRules(n);
         Node newN = resultNode(result);
      
         if (newN != n) {
            changed = true;
            n = newN;
         }
      }
   
      return n;
   }

   static Node resultNode(Node[] r) {
      return r[0];
   }

   // Apply rules recursively
   static Node[] applyAllRules(Node n) {
      // 1. Recursively simplify children
      if (n instanceof Not) {
         Not nn = (Not) n;
         Node[] rc = applyAllRules(nn.x);
         nn.x = rc[0];
      }
      if (n instanceof And) {
         And a = (And) n;
         Node[] lc = applyAllRules(a.left);
         Node[] rc = applyAllRules(a.right);
         a.left = lc[0];
         a.right = rc[0];
      }
      if (n instanceof Or) {
         Or o = (Or) n;
         Node[] lc = applyAllRules(o.left);
         Node[] rc = applyAllRules(o.right);
         o.left = lc[0];
         o.right = rc[0];
      }
   
      // 2. Try rules at this node
      Node changed = applyRulesHere(n);
      return new Node[]{ changed };
   }


   // ===============================
   //    BOOLEAN RULE IMPLEMENTATION
   // ===============================

   static Node applyRulesHere(Node n) {
   
      // -------- Identity --------
      // X + 0 = X
      if (n instanceof Or) {
         Or o = (Or)n;
      
         if (o.right instanceof Const && !((Const)o.right).value) {
            Node after = o.left;
            trace("R4 Identity", n, after, o.toString());
            return after;
         }
         if (o.left instanceof Const && !((Const)o.left).value) {
            Node after = o.right;
            trace("R4 Identity", n, after, o.toString());
            return after;
         }
      }
   
      // X·1 = X
      if (n instanceof And) {
         And a = (And)n;
      
         if (a.right instanceof Const && ((Const)a.right).value) {
            Node after = a.left;
            trace("R4 Identity", n, after, a.toString());
            return after;
         }
         if (a.left instanceof Const && ((Const)a.left).value) {
            Node after = a.right;
            trace("R4 Identity", n, after, a.toString());
            return after;
         }
      }
   
      // -------- Null laws --------
      // X + 1 = 1
      if (n instanceof Or) {
         Or o = (Or)n;
      
         if (o.left instanceof Const && ((Const)o.left).value) {
            Node after = o.left;
            trace("R3 Null", n, after, o.toString());
            return after;
         }
         if (o.right instanceof Const && ((Const)o.right).value) {
            Node after = o.right;
            trace("R3 Null", n, after, o.toString());
            return after;
         }
      }
   
      // X·0 = 0
      if (n instanceof And) {
         And a = (And)n;
      
         if (a.left instanceof Const && !((Const)a.left).value) {
            Node after = a.left;
            trace("R3 Null", n, after, a.toString());
            return after;
         }
         if (a.right instanceof Const && !((Const)a.right).value) {
            Node after = a.right;
            trace("R3 Null", n, after, a.toString());
            return after;
         }
      }
   
      // -------- Complement --------
      // X + X' = 1
      if (n instanceof Or) {
         Or o = (Or)n;
         if (isComplement(o.left, o.right)) {
            Node after = new Const(true);
            trace("R6 Complement", n, after, o.toString());
            return after;
         }
      }
   
      // X·X' = 0
      if (n instanceof And) {
         And a = (And)n;
         if (isComplement(a.left, a.right)) {
            Node after = new Const(false);
            trace("R6 Complement", n, after, a.toString());
            return after;
         }
      }
   
      // -------- Idempotent --------
      // X + X = X
      if (n instanceof Or) {
         Or o = (Or)n;
         if (o.left.toString().equals(o.right.toString())) {
            Node after = o.left;
            trace("R2 Idempotent", n, after, o.toString());
            return after;
         }
      }
   
      // X·X = X
      if (n instanceof And) {
         And a = (And)n;
         if (a.left.toString().equals(a.right.toString())) {
            Node after = a.left;
            trace("R2 Idempotent", n, after, a.toString());
            return after;
         }
      }
   
      // -------- Absorption --------
      // X + X·Y = X
      if (n instanceof Or) {
         Or o = (Or)n;
         if (o.right instanceof And) {
            And a = (And)o.right;
            if (a.left.toString().equals(o.left.toString())) {
               Node after = o.left;
               trace("R10 Absorption", n, after, o.toString());
               return after;
            }
         }
         if (o.left instanceof And) {
            And a = (And)o.left;
            if (a.left.toString().equals(o.right.toString())) {
               Node after = o.right;
               trace("R10 Absorption", n, after, o.toString());
               return after;
            }
         }
      }
   
      // X·(X + Y) = X
      if (n instanceof And) {
         And a = (And)n;
         if (a.right instanceof Or) {
            Or o = (Or)a.right;
            if (o.left.toString().equals(a.left.toString())) {
               Node after = a.left;
               trace("R10 Absorption", n, after, a.toString());
               return after;
            }
         }
         if (a.left instanceof Or) {
            Or o = (Or)a.left;
            if (o.left.toString().equals(a.right.toString())) {
               Node after = a.right;
               trace("R10 Absorption", n, after, a.toString());
               return after;
            }
         }
      }
   
      // -------- Involution --------
      // (X')' = X
      if (n instanceof Not) {
         Not outer = (Not)n;
         if (outer.x instanceof Not) {
            Node after = ((Not)outer.x).x;
            trace("R7 Involution", n, after, outer.toString());
            return after;
         }
      }
   
      // -------- DeMorgan --------
      // (AB)' = A' + B'
      if (n instanceof Not && ((Not)n).x instanceof And) {
         And a = (And)((Not)n).x;
         Node after = new Or(new Not(a.left), new Not(a.right));
         trace("DM1", n, after, n.toString());
         return after;
      }
   
      // (A + B)' = A'B'
      if (n instanceof Not && ((Not)n).x instanceof Or) {
         Or o = (Or)((Not)n).x;
         Node after = new And(new Not(o.left), new Not(o.right));
         trace("DM2", n, after, n.toString());
         return after;
      }
   
      // ------ Distributive ------
      // X(Y + Z) = XY + XZ
      if (n instanceof And) {
         And a = (And)n;
         if (a.right instanceof Or) {
            Or o = (Or)a.right;
            Node after = new Or(new And(a.left, o.left),
                               new And(a.left, o.right));
            trace("R12 Distributive", n, after, a.toString());
            return after;
         }
         if (a.left instanceof Or) {
            Or o = (Or)a.left;
            Node after = new Or(new And(o.left, a.right),
                               new And(o.right, a.right));
            trace("R12 Distributive", n, after, a.toString());
            return after;
         }
      }
   
      return n;
   }


   static boolean isComplement(Node a, Node b) {
      if (a instanceof Not) {
         return ((Not)a).x.toString().equals(b.toString());
      }
      if (b instanceof Not) {
         return ((Not)b).x.toString().equals(a.toString());
      }
      return false;
   }


   // DRIVER
   public static void main(String[] args) {
      Scanner in = new Scanner(System.in);
   
      System.out.print("Enter Boolean expression: ");
      String expr = in.nextLine();
   
      Parser p = new Parser(expr);
      Node root = p.parse();
   
      System.out.println("Parsed:       " + root);
      Node simplified = simplify(root);
      System.out.println("Simplified:   " + simplified);
   }
}
