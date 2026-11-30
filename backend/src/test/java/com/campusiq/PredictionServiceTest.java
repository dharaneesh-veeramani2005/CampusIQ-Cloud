package com.campusiq;
import com.campusiq.service.PredictionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
class PredictionServiceTest {
    @TempDir Path temporary;
    @Test void noProductionModelDoesNotInventPredictions() throws Exception {
        assertFalse(new PredictionService("",false).predict(75.0,82.0,1.0).available());
    }
    @Test void invalidInputsNeverProducePredictions() throws Exception {
        var p=new PredictionService("",true);
        for(double invalid:new double[]{-1,101,Double.NaN,Double.POSITIVE_INFINITY}) {
            assertFalse(p.predict(invalid,70.0,1.0).available());
            assertFalse(p.predict(70.0,invalid,1.0).available());
        }
        for(double invalid:new double[]{-1,1.01,Double.NaN,Double.POSITIVE_INFINITY})
            assertFalse(p.predict(70.0,70.0,invalid).available());
        assertTrue(p.predict(0.0,0.0,0.0).available());
        assertTrue(p.predict(100.0,100.0,1.0).available());
    }
    @Test void productionRejectsSyntheticModels() throws Exception {
        var path=temporary.resolve("model.properties");
        Files.writeString(path,"provenance=SYNTHETIC_DEMO\n");
        assertThrows(IllegalStateException.class,()->new PredictionService(path.toString(),false));
    }
    @Test void validatesContractAndSupportsDeterministicInference() throws Exception {
        var path=temporary.resolve("model.properties");
        Files.writeString(path,"schema=1\nprovenance=HISTORICAL_UNVALIDATED\nfeatures=attendance_percent,academic_percent,submission_rate\nweights=-2,-4,-2\nintercept=4\n");
        var p=new PredictionService(path.toString(),false);
        assertEquals(.5,p.predict(50.0,50.0,.5).failureProbability(),1e-10);
        assertTrue(p.predict(90.0,90.0,1.0).failureProbability()<p.predict(30.0,30.0,.3).failureProbability());
        assertFalse(p.predict(null,70.0,1.0).available());
        Files.writeString(path,"schema=1\nprovenance=HISTORICAL_UNVALIDATED\nfeatures=wrong\n");
        assertThrows(IllegalStateException.class,()->new PredictionService(path.toString(),false));
    }
}
