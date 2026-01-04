from pydantic import BaseModel, Field, EmailStr
from typing import Optional, Dict, Any
from datetime import datetime
from uuid import UUID


class BatteryLogCreate(BaseModel):
    voltage: int = Field(..., description="Voltage in mV")
    level: int = Field(..., ge=0, le=100)
    temperature: int = Field(..., description="Temperature in 0.1 degrees Celsius")
    current_now: int = Field(..., description="Current in microamperes (µA)")
    power: float = Field(..., description="Calculated power in Watts")
    status: str
    health: str
    plugged: str


class StatusResponse(BaseModel):
    status: str = "ok"


class AnomalyResponse(BaseModel):
    id: int
    anomaly_type: str
    severity: str
    description: str
    voltage_value: Optional[int] = None
    temperature_value: Optional[int] = None
    detected_at: datetime

    class Config:
        from_attributes = True


class UserSettings(BaseModel):
    monitoring_interval: Optional[int] = 30
    voltage_threshold_high: Optional[int] = 4500
    voltage_threshold_low: Optional[int] = 3300
    temperature_threshold: Optional[int] = 450
    notifications_enabled: Optional[bool] = True
    critical_only: Optional[bool] = False


class DeviceCreate(BaseModel):
    device_name: str
    manufacturer: str
    model: str
    android_version: str
    device_unique_id: str


class DeviceResponse(BaseModel):
    id: UUID
    device_name: str
    model: str
    is_active: bool
    last_seen: Optional[datetime] = None

    last_voltage: Optional[int] = None
    last_temperature: Optional[int] = None
    last_level: Optional[int] = None

    class Config:
        from_attributes = True


class UserCreate(BaseModel):
    email: EmailStr
    password: str
    full_name: Optional[str] = None


class UserResponse(BaseModel):
    id: UUID
    email: EmailStr
    full_name: Optional[str] = None
    settings: Optional[Dict[str, Any]] = None

    class Config:
        from_attributes = True


class Token(BaseModel):
    access_token: str
    token_type: str


class StatsResponse(BaseModel):
    min_voltage: int = 0
    max_voltage: int = 0
    avg_voltage: float = 0.0
    avg_temperature: float = 0.0
    total_anomalies: int = 0


class FCMTokenCreate(BaseModel):
    token: str
    platform: str