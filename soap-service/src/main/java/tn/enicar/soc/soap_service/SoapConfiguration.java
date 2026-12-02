package tn.enicar.soc.soap_service;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

@Configuration
public class SoapConfiguration {
    @Bean
    XsdSchema garageVerificationSchema() {
        return new SimpleXsdSchema(new ClassPathResource("garage-verification.xsd"));
    }

    @Bean
    DefaultWsdl11Definition garageVerification(XsdSchema garageVerificationSchema) {
        var wsdl = new DefaultWsdl11Definition();
        wsdl.setPortTypeName("GarageVerificationPort");
        wsdl.setLocationUri("/ws");
        wsdl.setTargetNamespace("http://enicar.tn/soc/garage-verification");
        wsdl.setSchema(garageVerificationSchema);
        return wsdl;
    }
}
