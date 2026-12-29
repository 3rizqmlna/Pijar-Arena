package id.pijar.game;
public class FieldLogTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        FieldLog f=new FieldLog(1000,90,315);
        f.ping(-3);f.ping(25);f.ping(35);
        f.accuracy(900,100);f.accuracy(1010,20);f.accuracy(1010,70);f.accuracy(1040,30);
        f.temperature(372);f.stats(10,7);f.stats(10,7);
        String s=f.finish(61000,"FFA",true,88,350);
        check(s.contains("60 dtk")&&s.contains("10 / 7 (70.0%)")&&s.contains("30.0 / 35.0 ms (n=2)"));
        check(s.contains("2.5 / 3.0 m (n=2)")&&s.contains("90% → 88%")&&s.contains("37.2 °C"));
        FieldLog next=new FieldLog(0,-1,-1);
        next.stats(1,2);
        String missing=next.finish(5000,"FFA",false,-1,-1);
        check(missing.contains("kena  —")&&missing.contains("— → —")&&!missing.contains("n="));
        next.stats(0,0);
        check(next.finish(6000,"FFA",false,-1,-1).contains("0 / 0"));
        System.out.println("Field log: samples, duplicate fixes, results, no sensors and reset OK");
    }
}
