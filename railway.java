import java.util.Arrays;
import java.util.Comparator;
public class railway {
   public static void main(String args[])
    {
        int train[][]={{5,24},{39,60},{5,28},{27,40},{50,90}}; //5 trains timings(start and end)
        Arrays.sort(train,Comparator.comparingDouble(o->o[1]));
        int traincount=1;
        int prev_arrival=train[0][1];
        int[] schedule=new int[train.length];
        for(int i=0; i<train.length; i++)
        {
            System.out.print("Train"+(i+1)+": ");
            for(int j=0; j<=1; j++)
            {
                System.out.print(train[i][j]+"| ");
            }
            System.out.println("");
        }

        for(int i=1; i<train.length; i++)
        {
            if(train[i][0]>prev_arrival)
            {
                traincount++;
                prev_arrival=train[i][1];
                schedule[i]=i;
            }
            else{
                schedule[i]=0;
            }
        }
        
        System.out.println("Number of Trains can run easily without any conflict: "+traincount);
        
        for(int i=0;i<train.length;i++){
            if(i==0)
            {
                System.out.print("Train" +(i+1));
                System.out.println("will go as usual");
            }
            else{
                if(schedule[i]==0)
                {
                     System.out.print("Train" +(i+1));
                     System.out.println("will not run!");
                }
                else{
                System.out.print("Train" +(i+1));
                System.out.println("will go as usual");
                    
                }
            }
        }
    } 
}
