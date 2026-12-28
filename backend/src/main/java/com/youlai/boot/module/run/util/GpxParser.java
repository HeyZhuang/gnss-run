package com.youlai.boot.module.run.util;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;
import java.io.InputStream;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * GPX 解析器（StAX 流式解析，兼容 Garmin / Apple Health 扩展字段）
 *
 * <p>支持字段：trkpt[lat,lon] / ele / time / hr / cad / speed（按标签本地名匹配，忽略命名空间差异）</p>
 */
public class GpxParser {

    private GpxParser() {
    }

    public static List<RawPoint> parse(InputStream in) throws Exception {
        XMLInputFactory factory = XMLInputFactory.newInstance();
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);

        List<RawPoint> points = new ArrayList<>();
        XMLStreamReader reader = factory.createXMLStreamReader(in, "UTF-8");
        RawPoint current = null;

        while (reader.hasNext()) {
            int event = reader.next();
            if (event == XMLStreamConstants.START_ELEMENT) {
                String name = reader.getLocalName();
                switch (name) {
                    case "trkpt", "rtept" -> {
                        current = new RawPoint();
                        current.setLat(parseDouble(reader.getAttributeValue(null, "lat")));
                        current.setLng(parseDouble(reader.getAttributeValue(null, "lon")));
                    }
                    case "ele" -> {
                        if (current != null) {
                            current.setEle(parseDouble(reader.getElementText()));
                        }
                    }
                    case "time" -> {
                        if (current != null) {
                            current.setTs(parseTime(reader.getElementText()));
                        }
                    }
                    case "hr" -> {
                        if (current != null) {
                            current.setHr(parseInt(reader.getElementText()));
                        }
                    }
                    case "cad" -> {
                        if (current != null) {
                            current.setCadence(parseInt(reader.getElementText()));
                        }
                    }
                    case "speed" -> {
                        if (current != null) {
                            current.setSpeed(parseDouble(reader.getElementText()));
                        }
                    }
                    default -> {
                    }
                }
            } else if (event == XMLStreamConstants.END_ELEMENT) {
                String name = reader.getLocalName();
                if (("trkpt".equals(name) || "rtept".equals(name)) && current != null) {
                    if (current.getLat() != null && current.getLng() != null) {
                        points.add(current);
                    }
                    current = null;
                }
            }
        }
        reader.close();
        return points;
    }

    private static Double parseDouble(String text) {
        if (text == null) {
            return null;
        }
        try {
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer parseInt(String text) {
        if (text == null) {
            return null;
        }
        try {
            return (int) Math.round(Double.parseDouble(text.trim()));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Long parseTime(String text) {
        if (text == null) {
            return null;
        }
        try {
            return OffsetDateTime.parse(text.trim()).toInstant().toEpochMilli();
        } catch (Exception e) {
            return null;
        }
    }
}
