package id.pijar.game;
public final class PriorityTest {
 public static void main(String[] args){
  for(String update:new String[]{"S 1 3 3 345","X 0","PLAY 0","E 100","MAP 0"})
   if(!Online.periodic("ALL "+update))throw new AssertionError(update);
  for(String action:new String[]{"S 0 3 0","S 2 3 3","HIT 1 10 0","KILL 1 0","RESET","GRID 1 2 3 4 5","SHOT 1","START","SYNC 2345","CAST 0","RELOAD","STATS 0","PONG 123 0","ROOM 1","TEST 1 3","CHECKED 2 33 1","TRANSFER 1","ECHO 0","POST 1","RULE 1"})
   if(Online.periodic("ALL "+action)||Online.periodic("PEER "+action))throw new AssertionError(action);
  System.out.println("PASS: only repeatable match samples use the secondary slot. Control and score events stay ordered.");
 }
}
