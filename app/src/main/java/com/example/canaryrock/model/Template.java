package com.example.canaryrock.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;

//content picker -> Type -> files : each file = Label + content
@Data @Getter @Builder @AllArgsConstructor
public final class Template {
    private final String type;
    private final String label;
    private final String content;
}
