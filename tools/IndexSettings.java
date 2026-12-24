import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.nio.file.*;
import java.util.*;
import javax.tools.ToolProvider;

/** Build-only. Read literal setting names and routes without constructing hidden Minecraft screens. */
public class IndexSettings extends TreeScanner<Void,IndexSettings.Route> {
    record Route(String page,int tab,int effect) {
        Route tab(int n) { return new Route(page,n,-1); }
    }
    final Set<String> rows = new LinkedHashSet<>();
    static final Set<String> controls = Set.of("chatColor","bind","colorField","toggle","select","selectEnum","action","full","slider",
        "field","sound","row","hudStyle","control");
    static String literal(Tree t) {
        return t instanceof LiteralTree l && l.getValue() instanceof String s ? s : "";
    }
    void add(Route r,String label,String keywords) {
        if (!label.isBlank()) rows.add(String.join("\t",r.page,""+r.tab,""+r.effect,label,keywords).replace('\n',' '));
    }
    @Override public Void visitIf(IfTree node, Route r) {
        var test = ((ParenthesizedTree)node.getCondition()).getExpression();
        if (test instanceof MethodInvocationTree call && call.getMethodSelect().toString().equals("section.equals")) {
            scan(node.getThenStatement(),new Route(literal(call.getArguments().getFirst()),0,-1));
            scan(node.getElseStatement(),r);
        } else if (test instanceof BinaryTree b && b.getKind()==Tree.Kind.EQUAL_TO && b.getLeftOperand().toString().equals("tab")) {
            int n=Integer.parseInt(b.getRightOperand().toString());
            scan(node.getThenStatement(),r.tab(n));
            scan(node.getElseStatement(),r.tab(n+1));
        } else super.visitIf(node,r);
        return null;
    }
    @Override public Void visitSwitch(SwitchTree node,Route r) {
        if(!node.getExpression().toString().equals("(effects)"))return super.visitSwitch(node,r);
        for(var c:node.getCases()){
            int i=Integer.parseInt(c.getExpressions().getFirst().toString());
            var sub=new Route(r.page,r.tab,i);
            if(i==3)add(sub,"Reward titles","customize headings tiers win lose");
            scan(c.getBody(),sub);
        }
        return null;
    }
    @Override public Void visitMethodInvocation(MethodInvocationTree call,Route r){
        String method=call.getMethodSelect().toString();
        var args=call.getArguments();
        if(method.equals("tabs")){
            for(int i=0;i<args.size() && (!r.page.equals("Speedruns") || i<3);i++)add(r.tab(i),literal(args.get(i)),"");
        }else if((controls.contains(method) || method.equals("countField") || method.equals("textField")) && !args.isEmpty()){
            String desc=args.size()>1?literal(args.get(1)):"";
            if(method.equals("hudStyle"))desc+=" simple detailed fancy backdrop";
            add(r,literal(args.getFirst()),desc);
        }
        return super.visitMethodInvocation(call,r);
    }
    @Override public Void visitMethod(MethodTree node,Route r) {
        String method=node.getName().toString();
        if(method.equals("page"))scan(node.getBody(),r);
        if(method.equals("landmarks") && r.page.equals("Map layers"))scan(node.getBody(),r.tab(1));
        if(r.page.equals("CN Rewards")){
            int tab=List.of("animation","chances","timing","effects","audio").indexOf(method);
            if(tab>=0)scan(node.getBody(),r.tab(tab));
        }
        return null;
    }
    public static void main(String[] args)throws Exception{
        var compiler=ToolProvider.getSystemJavaCompiler();
        var index=new IndexSettings();
        try(var fm=compiler.getStandardFileManager(null,null,java.nio.charset.StandardCharsets.UTF_8)){
            var files=fm.getJavaFileObjects(args[0]+"/StudySettings.java",args[0]+"/CnRewardSettings.java",args[0]+"/MapSheet.java",args[0]+"/RarityEditor.java");
            var task=(JavacTask)compiler.getTask(null,fm,null,List.of("-proc:none"),null,files);
            for(var unit:task.parse()){
                var source=unit.getSourceFile().getName();
                String page=source.endsWith("CnRewardSettings.java")?"CN Rewards":source.endsWith("MapSheet.java")?"Map layers":source.endsWith("RarityEditor.java")?"Item rarity backgrounds":"Tool finder";
                index.scan(unit,new Route(page,0,-1));
            }
        }
        if(index.rows.isEmpty())throw new IllegalStateException("No settings discovered");
        Files.write(Path.of(args[1]),index.rows);
        System.out.println("Indexed "+index.rows.size()+" settings and tabs.");
    }
}
