package com.example.canaryrock.utils;

import android.content.Context;

import com.example.canaryrock.R;
import com.example.canaryrock.model.Template;

import java.util.ArrayList;
import java.util.List;

import lombok.NoArgsConstructor;

@NoArgsConstructor
public final class TemplateUtil {
    public static List<Template> allTemplates (Context context){
        //get all , labels -> contents -> types New templates same index
        String[] labels =context.getResources().getStringArray(R.array.template_labels);
        String[] contents= context.getResources().getStringArray(R.array.template_content);
        String[] types = {".env", ".json", ".conf", ".csv"};

        List<Template> list = new ArrayList<>();
        for(int i=0; i< types.length;i++){
            list.add(new Template(types[i],labels[i],contents[i]));
        }

        return list;

    }
}
