package com.example.canaryrock.model;

import com.google.firebase.firestore.ServerTimestamp;
import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Report {
    private String id;

    //which file is this about ?
    private String fileId;
    private String fileName;

    //WHAT changed the delta , better
    private String changeSummary;

    private String accessedBy;

    private String location;

    private int accessCountAfter;

    @ServerTimestamp
    private Date createdAt;
}