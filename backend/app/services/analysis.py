from sqlalchemy.ext.asyncio import AsyncSession
from datetime import datetime
from app import models, schemas

VOLTAGE_SPIKE_THRESHOLD = 0.20  # 20%
RAPID_DISCHARGE_THRESHOLD = 30.0  # % за годину


async def analyze_battery_data(
        log: schemas.BatteryLogCreate,
        device: models.Device,
        db: AsyncSession
):
    anomalies_found = []

    settings = {
        "temp_limit": 450,
        "volt_max": 4500,
        "volt_min": 3300
    }

    if log.temperature >= settings["temp_limit"]:
        anomalies_found.append({
            "type": "OVERHEAT",
            "severity": "CRITICAL",
            "desc": f"Temperature {log.temperature / 10}°C exceeds limit"
        })

    if log.voltage > settings["volt_max"]:
        anomalies_found.append({
            "type": "OVER_VOLTAGE",
            "severity": "HIGH",
            "desc": f"Voltage {log.voltage}mV too high"
        })

    if log.health != "Good" and log.health != "Unknown":
        anomalies_found.append({
            "type": "HEALTH_DEGRADATION",
            "severity": "MEDIUM",
            "desc": f"Battery health: {log.health}"
        })


    if device.last_voltage is not None and device.last_log_timestamp is not None:
        prev_voltage = device.last_voltage
        delta_v = abs(log.voltage - prev_voltage)

        if prev_voltage > 0 and (delta_v / prev_voltage) > VOLTAGE_SPIKE_THRESHOLD:
            anomalies_found.append({
                "type": "VOLTAGE_SPIKE",
                "severity": "CRITICAL",
                "desc": f"Sudden voltage change of {delta_v}mV detected"
            })

        prev_level = device.last_level if device.last_level else log.level
        time_diff = datetime.utcnow() - device.last_log_timestamp.replace(tzinfo=None)
        hours = time_diff.total_seconds() / 3600.0

        if 0 < hours < 1.0:
            level_drop = prev_level - log.level
            if level_drop > 0:
                rate = level_drop / hours
                if rate > RAPID_DISCHARGE_THRESHOLD:
                    anomalies_found.append({
                        "type": "RAPID_DISCHARGE",
                        "severity": "HIGH",
                        "desc": f"Discharging at {int(rate)}% per hour"
                    })

    if anomalies_found:
        for item in anomalies_found:
            new_anomaly = models.Anomaly(
                device_id=device.id,
                anomaly_type=item["type"],
                severity=item["severity"],
                voltage_value=log.voltage,
                temperature_value=log.temperature,
                description=item["desc"],
                is_resolved=False
            )
            db.add(new_anomaly)

            if item["severity"] in ["HIGH", "CRITICAL"]:
                print(f"PUSH NOTIFICATION SENT TO USER: {item['type']} - {item['desc']}")

        await db.commit()