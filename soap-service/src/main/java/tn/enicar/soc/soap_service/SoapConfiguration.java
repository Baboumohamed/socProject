package tn.enicar.soc.soap_service;

import java.util.Properties;

import javax.xml.namespace.QName;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.soap.SoapFault;
import org.springframework.ws.soap.server.endpoint.SoapFaultDefinition;
import org.springframework.ws.soap.server.endpoint.SoapFaultMappingExceptionResolver;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

@Configuration
public class SoapConfiguration {
    private static final String NAMESPACE = "http://enicar.tn/soc/garage-verification";

    @Bean
    XsdSchema garageVerificationSchema() {
        return new SimpleXsdSchema(new ClassPathResource("garage-verification.xsd"));
    }

    @Bean
    DefaultWsdl11Definition garageVerification(XsdSchema garageVerificationSchema) {
        var wsdl = new DefaultWsdl11Definition();
        wsdl.setPortTypeName("GarageVerificationPort");
        wsdl.setLocationUri("/ws");
        wsdl.setTargetNamespace(NAMESPACE);
        wsdl.setSchema(garageVerificationSchema);
        return wsdl;
    }

    @Bean
    SoapFaultMappingExceptionResolver exceptionResolver() {
        SoapFaultMappingExceptionResolver resolver = new SoapFaultMappingExceptionResolver() {
            @Override
            protected void customizeFault(Object endpoint, Exception ex, SoapFault fault) {
                if (ex instanceof SoapServiceFault faultEx) {
                    var detail = fault.addFaultDetail();
                    detail.addFaultDetailElement(new QName(NAMESPACE, "errorCode")).addText(faultEx.getCode());
                    detail.addFaultDetailElement(new QName(NAMESPACE, "errorMessage")).addText(faultEx.getMessage());
                }
            }
        };
        SoapFaultDefinition defaultFault = new SoapFaultDefinition();
        defaultFault.setFaultCode(SoapFaultDefinition.SERVER);
        resolver.setDefaultFault(defaultFault);

        Properties mappings = new Properties();
        mappings.setProperty(SoapServiceFault.class.getName(), SoapFaultDefinition.CLIENT.toString());
        mappings.setProperty(IllegalArgumentException.class.getName(), SoapFaultDefinition.CLIENT.toString());
        mappings.setProperty(SecurityException.class.getName(), SoapFaultDefinition.CLIENT.toString());
        resolver.setExceptionMappings(mappings);
        resolver.setOrder(1);
        return resolver;
    }

    public static class SoapServiceFault extends RuntimeException {
        private final String code;

        public SoapServiceFault(String code, String message) {
            super(message);
            this.code = code;
        }

        public String getCode() {
            return code;
        }
    }
}
