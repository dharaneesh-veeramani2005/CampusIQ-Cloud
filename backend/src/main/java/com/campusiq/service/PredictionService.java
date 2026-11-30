package com.campusiq.service;

import com.campusiq.dto.Views.Prediction;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

/** Inference for the exact feature contract exported by ai/train.py. */
@Service
public class PredictionService {
    private final double[] weights;
    private final double intercept;
    private final String provenance;
    public PredictionService(@Value("${app.model-path:}") String path,@Value("${app.allow-demo-model:false}") boolean allowDemo) throws IOException {
        if (path.isBlank() && !allowDemo) { weights=null;intercept=0;provenance="UNAVAILABLE";return; }
        Properties model=new Properties();
        try (InputStream stream=path.isBlank()?new ClassPathResource("demo-model.properties").getInputStream():Files.newInputStream(Path.of(path))) { model.load(stream); }
        provenance=model.getProperty("provenance","");
        if (!Set.of("SYNTHETIC_DEMO","HISTORICAL_UNVALIDATED","HISTORICAL_VALIDATED").contains(provenance)) throw new IllegalStateException("Unknown model provenance");
        if (provenance.equals("SYNTHETIC_DEMO") && !allowDemo) throw new IllegalStateException("Synthetic models are prohibited outside demo mode");
        if (!"1".equals(model.getProperty("schema")) || !"attendance_percent,academic_percent,submission_rate".equals(model.getProperty("features"))) throw new IllegalStateException("Unsupported model feature contract");
        weights=Arrays.stream(model.getProperty("weights","").split(",")).mapToDouble(Double::parseDouble).toArray();
        intercept=Double.parseDouble(model.getProperty("intercept","NaN"));
        if (weights.length!=3 || Arrays.stream(weights).anyMatch(w->!Double.isFinite(w)) || !Double.isFinite(intercept)) throw new IllegalStateException("Invalid model coefficients");
    }
    public Prediction predict(Double attendance,Double academic,Double submissionRate) {
        if (weights==null) return new Prediction(false,provenance,null,"No performance model configured.");
        if (attendance==null || academic==null || submissionRate==null) return new Prediction(false,provenance,null,"Insufficient attendance, assessment or past-due assignment data.");
        if (!Double.isFinite(attendance) || !Double.isFinite(academic) || !Double.isFinite(submissionRate)
            || attendance<0 || attendance>100 || academic<0 || academic>100 || submissionRate<0 || submissionRate>1)
            return new Prediction(false,provenance,null,"Model inputs must be finite values within the supported ranges.");
        double z=intercept+weights[0]*attendance/100+weights[1]*academic/100+weights[2]*submissionRate;
        double probability=1/(1+Math.exp(-Math.max(-40,Math.min(40,z))));
        String message=provenance.equals("SYNTHETIC_DEMO")?"Illustrative prediction from synthetic training data; not suitable for student decisions.":
            provenance.equals("HISTORICAL_UNVALIDATED")?"Experimental model: prospective validation and calibration are required.":"Advisory prediction; faculty review required.";
        return new Prediction(true,provenance,probability,message);
    }
}
